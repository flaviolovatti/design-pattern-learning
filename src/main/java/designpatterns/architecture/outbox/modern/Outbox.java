package designpatterns.architecture.outbox.modern;

import designpatterns.architecture.outbox.Broker;
import designpatterns.architecture.outbox.BrokerRejected;
import designpatterns.architecture.outbox.BrokerTimeout;
import designpatterns.architecture.outbox.BrokerUnavailable;
import designpatterns.architecture.outbox.Crash;
import designpatterns.architecture.outbox.Database;
import designpatterns.architecture.outbox.DbException;
import designpatterns.architecture.outbox.Inventory;
import designpatterns.architecture.outbox.Message;
import designpatterns.architecture.outbox.Order;
import designpatterns.architecture.outbox.Sample;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Moderno: os eventos como records selados com um codec exaustivo, a linha do outbox como record,
 * o resultado de cada tentativa do relay como {@code Published | Retry | DeadLetter}, backoff por linha,
 * ordem garantida por agregado (e não pelo outbox inteiro) e um consumidor idempotente com {@code Set.add}.
 */
public final class Outbox {

    private Outbox() {
    }

    // ---------- eventos ----------

    public sealed interface OrderEvent permits OrderPaid, InvoiceRequested {
        String orderId();
    }

    public record OrderPaid(String orderId, List<Order.Line> lines) implements OrderEvent {
        public OrderPaid {
            lines = List.copyOf(lines);
        }
    }

    public record InvoiceRequested(String orderId, String customer, long totalCents) implements OrderEvent { }

    /** Um evento novo no sealed quebra a compilação aqui, nos dois sentidos: ninguém esquece o formato. */
    public static final class Codec {
        private Codec() {
        }

        public static String type(OrderEvent e) {
            return switch (e) {
                case OrderPaid p -> "OrderPaid";
                case InvoiceRequested i -> "InvoiceRequested";
            };
        }

        public static String encode(OrderEvent e) {
            return switch (e) {
                case OrderPaid(var id, var lines) -> new Order(0, id, "", lines, 0).payload();
                case InvoiceRequested(var id, var customer, var total) -> customer + ";" + total;
            };
        }

        public static OrderEvent decode(Message m) {
            return switch (m.type()) {
                case "OrderPaid" -> new OrderPaid(m.aggregateId(), Order.parse(m.payload()));
                case "InvoiceRequested" -> {
                    String[] p = m.payload().split(";");
                    yield new InvoiceRequested(m.aggregateId(), p[0], Long.parseLong(p[1]));
                }
                default -> throw new IllegalArgumentException("tipo desconhecido: " + m.type());
            };
        }
    }

    // ---------- a linha do outbox e o resultado de cada tentativa ----------

    public record Row(long seq, String id, String aggregateId, String type, String payload,
                      long createdAt, int attempts, long nextAttemptAt) {

        static Row from(Map<String, Object> r) {
            return new Row((Long) r.get("seq"), (String) r.get("id"), (String) r.get("aggregate_id"), (String) r.get("type"),
                    (String) r.get("payload"), (Long) r.get("created_at"), (Integer) r.get("attempts"), (Long) r.get("next_attempt_at"));
        }

        Message message() {
            return new Message(id, type, aggregateId, payload);
        }
    }

    public sealed interface Outcome permits Published, Retry, DeadLetter {
        Row row();
    }

    public record Published(Row row, long at) implements Outcome {
        public long lagSeconds() {
            return at - row.createdAt();
        }
    }

    public record Retry(Row row, int attempt, long nextAt, String reason) implements Outcome { }

    public record DeadLetter(Row row, String reason) implements Outcome { }

    // ---------- quem grava ----------

    /** Grava o pedido e os dois eventos na mesma transação. */
    public static final class Writer {
        private final Database db;

        public Writer(Database db) {
            this.db = db;
        }

        public boolean place(Order o, long now) {
            List<OrderEvent> events = List.of(
                    new OrderPaid(o.id(), o.lines()),
                    new InvoiceRequested(o.id(), o.customer(), o.totalCents()));
            db.begin();
            try {
                db.insert("orders", o.id(), Map.of("id", o.id(), "status", "PAGO", "total_cents", o.totalCents()));
                for (OrderEvent e : events) {
                    long seq = db.nextSequence();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("seq", seq);
                    row.put("id", "M-" + seq);
                    row.put("aggregate_id", e.orderId());
                    row.put("type", Codec.type(e));
                    row.put("payload", Codec.encode(e));
                    row.put("created_at", now);
                    row.put("attempts", 0);
                    row.put("next_attempt_at", now);
                    row.put("status", "PENDENTE");
                    db.insert("outbox", "M-" + seq, row);
                }
                db.insert("loyalty", o.id(), Map.of("customer", o.customer(), "points", o.totalCents() / 100));
                db.commit();
            } catch (DbException e) {
                db.rollback();
                return false;
            }
            if (Sample.crashes(o)) {
                throw new Crash("depois do commit");
            }
            return true;
        }
    }

    // ---------- o relay ----------

    public static final class Relay {
        private final Database db;
        private final Broker broker;
        private final int maxAttempts;

        public Relay(Database db, Broker broker, int maxAttempts) {
            this.db = db;
            this.broker = broker;
            this.maxAttempts = maxAttempts;
        }

        /** Em produção: agendado a cada N segundos. A demo chama {@link #step(long)} com um relógio simulado. */
        public ScheduledFuture<?> start(ScheduledExecutorService scheduler, LongSupplier clock, long periodSeconds) {
            return scheduler.scheduleAtFixedRate(() -> step(clock.getAsLong()), periodSeconds, periodSeconds, TimeUnit.SECONDS);
        }

        /**
         * Uma rodada. A ordem vale por agregado: se uma linha de P-1003 está esperando nova tentativa,
         * as linhas seguintes de P-1003 esperam junto, e as dos outros pedidos seguem.
         */
        public List<Outcome> step(long now) {
            List<Outcome> out = new ArrayList<>();
            Set<String> blocked = new HashSet<>();
            List<Row> pending = db.select("outbox", r -> "PENDENTE".equals(r.get("status")),
                    Comparator.comparingLong(r -> (Long) r.get("seq"))).stream().map(Row::from).toList();
            for (Row row : pending) {
                if (blocked.contains(row.aggregateId())) {
                    continue;
                }
                if (row.nextAttemptAt() > now) {
                    blocked.add(row.aggregateId());
                    continue;
                }
                Outcome o = attempt(row, now);
                out.add(o);
                switch (o) {
                    case Published p -> db.update("outbox", row.id(), Map.of("status", "ENVIADO"));
                    case DeadLetter d -> db.update("outbox", row.id(), Map.of("status", "DLQ", "reason", d.reason()));
                    case Retry r -> {
                        db.update("outbox", row.id(), Map.of("attempts", r.attempt(), "next_attempt_at", r.nextAt()));
                        blocked.add(row.aggregateId());
                    }
                }
                if (o instanceof Retry r && r.reason().equals("broker indisponível")) {
                    break;   // o broker caiu: não adianta tentar as outras agora
                }
            }
            return out;
        }

        private Outcome attempt(Row row, long now) {
            try {
                broker.publish(row.message());
                return new Published(row, now);
            } catch (BrokerRejected e) {
                return new DeadLetter(row, e.getMessage());
            } catch (BrokerTimeout | BrokerUnavailable e) {
                int attempt = row.attempts() + 1;
                if (attempt >= maxAttempts) {
                    return new DeadLetter(row, attempt + " tentativas: " + e.getMessage());
                }
                return new Retry(row, attempt, now + backoff(attempt), e instanceof BrokerUnavailable ? "broker indisponível" : "timeout");
            }
        }

        /** 5 s, 10 s, 20 s, 40 s, 60 s, 60 s... */
        static long backoff(int attempt) {
            return Math.min(60, 5L << (attempt - 1));
        }

        public int pending() {
            return db.select("outbox", r -> "PENDENTE".equals(r.get("status")), (a, b) -> 0).size();
        }
    }

    // ---------- o consumidor ----------

    /**
     * Idempotente: {@code Set.add} devolve false para um id já visto. No serviço de estoque de verdade,
     * esse "visto" é uma tabela gravada na mesma transação local que a baixa.
     */
    public static final class Consumer implements java.util.function.Consumer<Message> {
        private final Inventory inventory;
        private final Set<String> seen = new HashSet<>();
        private int duplicates;

        public Consumer(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public void accept(Message m) {
            if (!seen.add(m.id())) {
                duplicates++;
                return;
            }
            switch (Codec.decode(m)) {
                case OrderPaid(var id, var lines) -> inventory.reserve(id, lines);
                case InvoiceRequested i -> inventory.invoice();
            }
        }

        public int duplicates() {
            return duplicates;
        }
    }
}
