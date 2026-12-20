package designpatterns.architecture.ports.modern;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O núcleo em Java moderno: as portas são interfaces funcionais reunidas num record, o desfecho é
 * uma hierarquia selada e o caso de uso é uma função. Ainda nenhum import de infraestrutura.
 */
public final class Checkout {

    private Checkout() {
    }

    public record Command(String customer, String email, Map<String, Integer> items, String token) {
        public Command {
            items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
        }
    }

    // ── portas de saída, uma função cada ─────────────────────────────────────
    public record Item(long priceCents, int available) {
    }

    @FunctionalInterface
    public interface Lookup { Item find(String sku); }

    @FunctionalInterface
    public interface Charge { Payment charge(String token, long cents); }

    @FunctionalInterface
    public interface Reserve { void reserve(String sku, int quantity); }

    @FunctionalInterface
    public interface Save { String save(Command command, long totalCents); }

    @FunctionalInterface
    public interface Notify { void confirmed(String email, String orderId, long totalCents); }

    public record Ports(Lookup lookup, Charge charge, Reserve reserve, Save save, Notify notifier) {
    }

    public sealed interface Payment {
        record Approved(String transactionId) implements Payment { }
        record Refused() implements Payment { }
        record Down(String provider) implements Payment { }
    }

    // ── o desfecho: cada caso carrega só o que tem ───────────────────────────
    public sealed interface Outcome {
        record Placed(String orderId, long totalCents) implements Outcome { }
        record OutOfStock(String sku, int available, int requested) implements Outcome { }
        record Declined(long totalCents) implements Outcome { }
        record Unavailable(String provider) implements Outcome { }
        /** Regra nova: pedido acima de R$ 1.000 vai para o antifraude antes de cobrar. */
        record NeedsReview(long totalCents) implements Outcome { }
    }

    static final long SHIPPING = 1990;
    static final long FREE_FROM = 20000;
    static final long REVIEW_ABOVE = 100000;

    public static Outcome place(Command c, Ports p) {
        long subtotal = 0;
        for (var e : c.items().entrySet()) {
            Item item = p.lookup().find(e.getKey());
            if (item.available() < e.getValue()) {
                return new Outcome.OutOfStock(e.getKey(), item.available(), e.getValue());
            }
            subtotal += item.priceCents() * e.getValue();
        }
        long total = subtotal + (subtotal >= FREE_FROM ? 0 : SHIPPING);
        if (total > REVIEW_ABOVE) {
            return new Outcome.NeedsReview(total);
        }
        return switch (p.charge().charge(c.token(), total)) {
            case Payment.Refused r -> new Outcome.Declined(total);
            case Payment.Down d -> new Outcome.Unavailable(d.provider());
            case Payment.Approved a -> {
                c.items().forEach(p.reserve()::reserve);
                String id = p.save().save(c, total);
                p.notifier().confirmed(c.email(), id, total);
                yield new Outcome.Placed(id, total);
            }
        };
    }
}
