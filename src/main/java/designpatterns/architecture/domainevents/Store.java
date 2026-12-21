package designpatterns.architecture.domainevents;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A loja de mentira: o banco de pedidos (com transação e falha de commit sob comando) e os sistemas
 * de fora, que não voltam atrás num rollback: e-mail, fidelidade, separação no CD, nota fiscal e cupons.
 */
public final class Store {

    public final Database db = new Database();
    public final Mailer mailer = new Mailer();
    public final Loyalty loyalty = new Loyalty();
    public final Warehouse warehouse = new Warehouse();
    public final Invoices invoices = new Invoices();
    public final Coupons coupons = new Coupons();

    /** Pedidos: status confirmado e, durante uma transação, as mudanças ainda não gravadas. */
    public static final class Database {
        private final Map<String, String> committed = new LinkedHashMap<>();
        private Map<String, String> tx;
        private boolean failNextCommit;
        private int commitsBeforeFailure = -1;

        Database() {
            Sample.ORDERS.forEach(o -> committed.put(o.id(), "PENDENTE"));
        }

        public void begin() {
            tx = new HashMap<>();
        }

        public void update(String id, String status) {
            if (tx == null) {
                committed.put(id, status);
            } else {
                tx.put(id, status);
            }
        }

        public void commit() {
            if (commitsBeforeFailure >= 0 && commitsBeforeFailure-- == 0) {
                failNextCommit = true;
            }
            if (failNextCommit) {
                failNextCommit = false;
                tx = null;
                throw new IllegalStateException("commit falhou: conexão com o banco caiu");
            }
            committed.putAll(tx);
            tx = null;
        }

        public void rollback() {
            tx = null;
        }

        public String status(String id) {
            return committed.get(id);
        }

        public void failNextCommit() {
            failNextCommit = true;
        }

        /** O commit falha depois de {@code n} commits bem-sucedidos (contando só os que chegam ao commit). */
        public void failNextCommitAfter(int n) {
            commitsBeforeFailure = n;
        }
    }

    public static final class Mailer {
        private final Set<String> downFor = new HashSet<>();
        private final Map<String, String> sent = new LinkedHashMap<>();

        public void send(String orderId, String to, String text) {
            if (downFor.contains(orderId)) {
                throw new IllegalStateException("SMTP fora do ar");
            }
            sent.put(orderId, to + ": " + text);
        }

        public void downFor(String orderId) {
            downFor.add(orderId);
        }

        public boolean sentFor(String orderId) {
            return sent.containsKey(orderId);
        }

        public int count() {
            return sent.size();
        }
    }

    public static final class Loyalty {
        private final Map<String, Long> byOrder = new LinkedHashMap<>();

        public void credit(String orderId, long points) {
            byOrder.merge(orderId, points, Long::sum);
        }

        public void debit(String orderId, long points) {
            byOrder.merge(orderId, -points, Long::sum);
        }

        public long pointsFor(String orderId) {
            return byOrder.getOrDefault(orderId, 0L);
        }

        public long total() {
            return byOrder.values().stream().mapToLong(Long::longValue).sum();
        }
    }

    public static final class Warehouse {
        private final Set<String> picking = new LinkedHashSet<>();

        public void pick(String orderId) {
            picking.add(orderId);
        }

        public void cancel(String orderId) {
            picking.remove(orderId);
        }

        public boolean picking(String orderId) {
            return picking.contains(orderId);
        }
    }

    public static final class Invoices {
        private final Map<String, Long> issued = new LinkedHashMap<>();

        public void issue(String orderId, long totalCents) {
            issued.put(orderId, totalCents);
        }

        public boolean issuedFor(String orderId) {
            return issued.containsKey(orderId);
        }
    }

    public static final class Coupons {
        private final List<String> issued = new ArrayList<>();

        public void issue(String orderId) {
            issued.add(orderId);
        }

        public int count() {
            return issued.size();
        }
    }

    /** O que aconteceu com um conjunto de pedidos, e o que não bate com o status no banco. */
    public record Audit(int paid, int mails, int points, int picking, int invoices,
                        int paidWithoutInvoice, int paidWithoutMail, int paidWithoutPoints,
                        int unpaidWithSideEffects) {
    }

    public Audit audit(List<String> ids) {
        int paid = 0, mails = 0, points = 0, picking = 0, inv = 0, noInv = 0, noMail = 0, noPts = 0, ghost = 0;
        for (String id : ids) {
            boolean p = "PAGO".equals(db.status(id));
            boolean m = mailer.sentFor(id), pt = loyalty.pointsFor(id) > 0, pk = warehouse.picking(id), iv = invoices.issuedFor(id);
            if (p) paid++;
            if (m) mails++;
            if (pt) points++;
            if (pk) picking++;
            if (iv) inv++;
            if (p && !iv) noInv++;
            if (p && !m) noMail++;
            if (p && !pt) noPts++;
            if (!p && (m || pt || pk || iv)) ghost++;
        }
        return new Audit(paid, mails, points, picking, inv, noInv, noMail, noPts, ghost);
    }

    public List<String> effectsOf(String id) {
        List<String> out = new ArrayList<>();
        if (mailer.sentFor(id)) out.add("e-mail");
        if (loyalty.pointsFor(id) > 0) out.add("pontos");
        if (warehouse.picking(id)) out.add("separação");
        if (invoices.issuedFor(id)) out.add("nota");
        return out;
    }
}
