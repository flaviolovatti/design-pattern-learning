package designpatterns.idioms.nullobject.modern;

import static designpatterns.common.Console.brl;

import designpatterns.idioms.nullobject.Closed;
import designpatterns.idioms.nullobject.Sample;
import designpatterns.idioms.nullobject.Sample.CouponData;
import designpatterns.idioms.nullobject.Sample.CustomerData;
import designpatterns.idioms.nullobject.Sample.OrderData;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Moderno: cada ausência tem a forma que merece.
 * <ul>
 *   <li>Desconto e fidelidade são tipos selados com o caso vazio explícito ({@code None}, {@code NonMember}):
 *       o {@code switch} exaustivo obriga quem calcula a decidir o que fazer com ele.</li>
 *   <li>"Pode não existir" no retorno vira {@code Optional}: visitante e região sem transportadora.</li>
 *   <li>Efeito colateral opcional (métrica, log) vira uma lambda que não faz nada.</li>
 * </ul>
 */
public final class Shop {

    private Shop() {
    }

    public sealed interface Discount permits None, Percent, Fixed { }

    /** O caso vazio é um record como os outros: aparece no switch, não num if esquecido. */
    public record None() implements Discount { }

    public record Percent(String code, int percent) implements Discount { }

    public record Fixed(String code, long cents) implements Discount { }

    public static final None NO_DISCOUNT = new None();

    public static long discountCents(Discount d, long subtotal) {
        return switch (d) {
            case None n -> 0;
            case Percent p -> subtotal * p.percent() / 100;
            case Fixed f -> Math.min(f.cents(), subtotal);
        };
    }

    static String receiptLine(Discount d) {
        return switch (d) {
            case None n -> "";
            case Percent(var code, var pct) -> " · cupom " + code;
            case Fixed(var code, var cents) -> " · cupom " + code;
        };
    }

    public sealed interface Membership permits Member, NonMember { }

    public record Member(String customerId) implements Membership { }

    public record NonMember() implements Membership { }

    public static final NonMember NON_MEMBER = new NonMember();

    public record Customer(String id, String name, Membership membership) { }

    /** Métrica como função: em teste, passe NOOP. */
    public static final Consumer<String> NOOP = event -> { };

    public static final class Store {
        private final Map<String, Customer> customers = new HashMap<>();
        private final Map<String, Long> balances = new HashMap<>();

        public Store() {
            for (CustomerData c : Sample.customers()) {
                customers.put(c.id(), new Customer(c.id(), c.name(), c.member() ? new Member(c.id()) : NON_MEMBER));
                if (c.member()) {
                    balances.put(c.id(), c.points());
                }
            }
        }

        /** Sem cupom é um desconto legítimo de zero: devolve o caso None, não um Optional. */
        public Discount discount(String code) {
            CouponData d = code == null ? null : Sample.COUPONS.get(code);
            if (d == null) {
                return NO_DISCOUNT;
            }
            return d.percent() > 0 ? new Percent(d.code(), d.percent()) : new Fixed(d.code(), d.fixedCents());
        }

        /** Visitante: o retorno diz que pode não haver cliente, e o chamador decide. */
        public Optional<Customer> customer(String id) {
            return Optional.ofNullable(id).map(customers::get);
        }

        public Optional<Long> rate(String region) {
            return Optional.ofNullable(Sample.RATES.get(region));
        }

        long credit(Member m, long points) {
            return balances.merge(m.customerId(), points, Long::sum);
        }

        public long balance(String customerId) {
            return balances.getOrDefault(customerId, 0L);
        }
    }

    public static final class Checkout {
        private final Store store;
        private final Consumer<String> metrics;

        public Checkout(Store store, Consumer<String> metrics) {
            this.store = store;
            this.metrics = metrics;
        }

        public Closed close(OrderData o) {
            long freight = store.rate(o.region())
                    .orElseThrow(() -> new IllegalStateException("ainda não entregamos em " + o.region()));
            Discount discount = store.discount(o.couponCode());
            long off = discountCents(discount, o.subtotalCents());
            long total = o.subtotalCents() - off + freight;
            Optional<Customer> customer = store.customer(o.customerId());
            Membership membership = customer.map(Customer::membership).orElse(NON_MEMBER);
            long points = switch (membership) {
                case Member m -> {
                    long p = total / 100;
                    store.credit(m, p);
                    yield p;
                }
                case NonMember n -> 0;
            };
            metrics.accept("checkout.closed");
            String who = customer.map(Customer::name).orElse("visitante");
            String pointsLine = membership instanceof Member ? " · +" + points + " pontos" : "";
            return new Closed(o.id(), o.subtotalCents(), off, freight, total, points,
                    who + " · " + brl(total) + receiptLine(discount) + pointsLine);
        }
    }
}
