package designpatterns.architecture.outbox;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.outbox.after.IdempotentStockConsumer;
import designpatterns.architecture.outbox.after.OutboxOrderService;
import designpatterns.architecture.outbox.after.OutboxRelay;
import designpatterns.architecture.outbox.before.NaiveStockConsumer;
import designpatterns.architecture.outbox.before.PublishAfterCommit;
import designpatterns.architecture.outbox.before.PublishInsideTransaction;
import designpatterns.architecture.outbox.modern.Outbox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Demo do Transactional Outbox: o serviço de pedidos grava o pedido pago e avisa o estoque pelo broker.
 * 200 pedidos com o mesmo plano de falhas em todos os cenários (veja {@link Sample}).
 * Acompanhe a saída junto com docs/architecture/42-outbox.html.
 */
public class OutboxDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_publishAfterCommit();
        scenario2_publishInsideTransaction();
        scenario3_outbox();
        scenario4_modern();
    }

    record Run(int paid, int errors, int crashes) { }

    /** Roda os 200 pedidos num serviço qualquer; a queda do processo derruba só aquele pedido. */
    static Run run(Database db, Function<Order, String> place, Runnable afterEach) {
        int errors = 0;
        int crashes = 0;
        for (Order o : Sample.orders()) {
            try {
                if (place.apply(o).startsWith("erro")) {
                    errors++;
                }
            } catch (Crash c) {
                crashes++;
                db.connectionLost();   // o processo sobe de novo; uma transação aberta é desfeita pelo banco
            }
            if (afterEach != null && o.index() % 10 == 0) {
                afterEach.run();
            }
        }
        return new Run(db.count("orders"), errors, crashes);
    }

    static Database database() {
        Database db = new Database();
        db.failInsertsWhen("loyalty", id -> (Integer.parseInt(id.substring(2)) - 1000) % 40 == 13);
        return db;
    }

    static Broker broker() {
        Broker b = new Broker();
        b.loseAckOnceFor(m -> Sample.ackLost(m.aggregateId()));
        return b;
    }

    static void printAudit(Audit.Report r) {
        say("pagos no banco de pedidos: %d", r.paid());
        say("%s órfãos (pagos e o estoque nunca soube)%s", r.orphans() > 0 ? "💥" : "✓", sample(r.orphanIds()));
        say("%s fantasmas (estoque baixou por pedido que não existe)%s", r.ghosts() > 0 ? "💥" : "✓", sample(r.ghostIds()));
        say("%s baixas em dobro%s", r.doubled() > 0 ? "💥" : "✓", sample(r.doubledIds()));
        if (r.unitsNotReserved() == 0 && r.unitsWronglyReserved() == 0) {
            say("estoque bate com as vendas, unidade por unidade");
        } else {
            say("estoque: %d unidades vendidas que não saíram · %d unidades baixadas sem venda", r.unitsNotReserved(), r.unitsWronglyReserved());
        }
    }

    private static String sample(List<String> ids) {
        if (ids.isEmpty()) {
            return ": 0";
        }
        return ": " + ids.size() + " (" + String.join(", ", ids.subList(0, Math.min(3, ids.size()))) + (ids.size() > 3 ? ", ..." : "") + ")";
    }

    static void scenario1_publishAfterCommit() {
        title("Cenário 1 — Antes: grava, faz commit e depois publica");
        Database db = database();
        Broker broker = broker();
        Inventory inv = new Inventory();
        PublishAfterCommit service = new PublishAfterCommit(db, broker);
        Run r = run(db, service::place, null);
        broker.drainTo(new NaiveStockConsumer(inv));
        say("200 pedidos: %d recusados pelo banco (rollback), %d quedas do processo entre o commit e o publish", r.errors(), r.crashes());
        say("%d timeouts no publish, cada um seguido de uma nova tentativa", service.retries());
        say("mensagens no tópico: %d · entregues ao estoque: %d", broker.accepted(), broker.delivered());
        section("Auditoria: banco de pedidos × estoque");
        printAudit(Audit.of(db, inv, Sample.orders()));
        say("Os 8 órfãos foram cobrados e nunca vão ser separados: o evento morreu com o processo.");
        say("As 10 baixas em dobro vêm do retry: o timeout não diz se o broker gravou, e ele tinha gravado.");
    }

    static void scenario2_publishInsideTransaction() {
        title("Cenário 2 — Antes: publica dentro da transação, antes do commit");
        Database db = database();
        Broker broker = broker();
        Inventory inv = new Inventory();
        PublishInsideTransaction service = new PublishInsideTransaction(db, broker);
        Run r = run(db, service::place, null);
        broker.drainTo(new NaiveStockConsumer(inv));
        say("200 pedidos: %d rollbacks depois do publish, %d quedas entre o publish e o commit", r.errors(), r.crashes());
        say("mensagens no tópico: %d · entregues ao estoque: %d", broker.accepted(), broker.delivered());
        section("Auditoria: banco de pedidos × estoque");
        printAudit(Audit.of(db, inv, Sample.orders()));
        say("Mover o publish trocou órfãos por fantasmas: o broker não participa da transação do banco,");
        say("e a mensagem que já saiu não volta no rollback. Nenhuma ordem das duas escritas resolve.");
    }

    static void scenario3_outbox() {
        title("Cenário 3 — Depois: tabela outbox na mesma transação, relay e consumidor idempotente");
        for (boolean idempotent : new boolean[] {false, true}) {
            Database db = database();
            Broker broker = broker();
            Inventory inv = new Inventory();
            OutboxOrderService service = new OutboxOrderService(db);
            OutboxRelay relay = new OutboxRelay(db, broker);
            Run r = run(db, service::place, () -> relay.pollOnce(50));
            relay.drain(50);
            IdempotentStockConsumer smart = new IdempotentStockConsumer(inv);
            broker.drainTo(idempotent ? smart : new NaiveStockConsumer(inv));

            section(idempotent ? "Com consumidor idempotente" : "Com o consumidor antigo, que baixa sempre");
            if (!idempotent) {
                say("200 pedidos: %d rollbacks (pedido e evento voltam juntos), %d quedas depois do commit", r.errors(), r.crashes());
                say("linhas no outbox: %d · relay: %d rodadas, %d publicações, %d timeouts (a linha volta na rodada seguinte)",
                        db.count("outbox"), relay.rounds(), relay.published(), relay.failures());
                Map<String, Object> p1007 = db.select("outbox", row -> "P-1007".equals(row.get("aggregate_id")), (a, b) -> 0).get(0);
                say("P-1007 (o processo caiu logo depois do commit): linha %s, status %s", p1007.get("id"), p1007.get("status"));
            }
            say("mensagens no tópico: %d · entregues: %d%s", broker.accepted(), broker.delivered(),
                    idempotent ? " · ignoradas por já vistas: " + smart.ignored() : "");
            printAudit(Audit.of(db, inv, Sample.orders()));
        }
        say("O outbox acaba com órfãos e fantasmas, mas entrega pelo menos uma vez:");
        say("os 10 timeouts viram cópias, e só o consumidor idempotente faz delas uma baixa só.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: eventos selados, Published | Retry | DeadLetter, broker fora do ar");
        Database db = database();
        Broker broker = new Broker(256);
        broker.loseAckOnceFor(m -> m.type().equals("OrderPaid") && Sample.ackLost(m.aggregateId()));
        Inventory inv = new Inventory();
        Outbox.Writer writer = new Outbox.Writer(db);
        Outbox.Relay relay = new Outbox.Relay(db, broker, 6);
        List<Outbox.Outcome> outcomes = new ArrayList<>();
        int peak = 0;
        long end = 0;
        for (long t = 1; t <= 1_000; t++) {
            if (t <= Sample.ORDERS) {
                Order o = Sample.orders().get((int) t - 1);
                try {
                    writer.place(o, t);
                } catch (Crash c) {
                    db.connectionLost();
                }
            }
            broker.setAvailable(t < 60 || t >= 90);
            if (t % 5 == 0) {
                peak = Math.max(peak, relay.pending());
                outcomes.addAll(relay.step(t));
            }
            if (t > Sample.ORDERS && relay.pending() == 0) {
                end = t;
                break;
            }
        }
        List<String> arrivals = new ArrayList<>();
        Outbox.Consumer consumer = new Outbox.Consumer(inv);
        broker.drainTo(m -> {
            arrivals.add(m.type() + "|" + m.aggregateId());
            consumer.accept(m);
        });

        long published = outcomes.stream().filter(o -> o instanceof Outbox.Published).count();
        long retries = outcomes.stream().filter(o -> o instanceof Outbox.Retry).count();
        long retriesDown = outcomes.stream().filter(o -> o instanceof Outbox.Retry r && r.reason().equals("broker indisponível")).count();
        List<Outbox.DeadLetter> dead = outcomes.stream().filter(o -> o instanceof Outbox.DeadLetter).map(o -> (Outbox.DeadLetter) o).toList();
        long maxLag = outcomes.stream().filter(o -> o instanceof Outbox.Published).mapToLong(o -> ((Outbox.Published) o).lagSeconds()).max().orElse(0);

        say("1 pedido por segundo; o broker fica fora do ar de t=60 s a t=90 s; o relay roda a cada 5 s.");
        say("linhas no outbox: %d (OrderPaid e InvoiceRequested de cada pedido pago, na mesma transação)", db.count("outbox"));
        say("Published: %d · Retry: %d (%d com o broker fora, %d timeouts) · DeadLetter: %d",
                published, retries, retriesDown, retries - retriesDown, dead.size());
        for (Outbox.DeadLetter d : dead) {
            say("  DeadLetter %s %s de %s: %s", d.row().id(), d.row().type(), d.row().aggregateId(), d.reason());
        }
        say("pico de linhas pendentes: %d · maior atraso até publicar: %d s · outbox vazio em t=%d s", peak, maxLag, end);

        section("Do lado do estoque");
        say("entregues: %d · cópias ignoradas pelo Set.add: %d · notas fiscais pedidas: %d", broker.delivered(), consumer.duplicates(), inv.invoices());
        Set<String> paidSeen = new HashSet<>();
        int outOfOrder = 0;
        for (String a : arrivals) {
            String[] p = a.split("\\|");
            if (p[0].equals("OrderPaid")) {
                paidSeen.add(p[1]);
            } else if (!paidSeen.contains(p[1]) && !p[1].equals("P-1150")) {
                outOfOrder++;
            }
        }
        say("InvoiceRequested que chegou antes do OrderPaid do mesmo pedido: %d (fora o P-1150, cujo OrderPaid está na dead letter)", outOfOrder);
        printAudit(Audit.of(db, inv, Sample.orders()));
        say("O único órfão é o P-1150, e ele não sumiu: está na dead letter com o motivo, esperando alguém.");
        say("A queda do broker só atrasou: nada se perdeu, e a ordem por pedido ficou de pé.");
    }
}
