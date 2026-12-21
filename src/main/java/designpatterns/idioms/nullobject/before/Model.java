package designpatterns.idioms.nullobject.before;

import designpatterns.idioms.nullobject.Sample;
import designpatterns.idioms.nullobject.Sample.CouponData;
import designpatterns.idioms.nullobject.Sample.CustomerData;

import java.util.HashMap;
import java.util.Map;

/**
 * O modelo do "antes": toda ausência é {@code null}. Quem recebe um objeto daqui precisa lembrar
 * de perguntar se ele existe, em todo lugar, para sempre.
 */
public final class Model {

    private Model() {
    }

    public static final class Coupon {
        private final CouponData data;

        Coupon(CouponData data) {
            this.data = data;
        }

        public long discountCents(long subtotal) {
            return data.percent() > 0 ? subtotal * data.percent() / 100 : Math.min(data.fixedCents(), subtotal);
        }

        public String label() {
            return data.code();
        }
    }

    public static final class Loyalty {
        private long points;

        Loyalty(long points) {
            this.points = points;
        }

        public long pointsFor(long totalCents) {
            return totalCents / 100;
        }

        public void credit(long p) {
            points += p;
        }

        public long points() {
            return points;
        }
    }

    public static final class Customer {
        private final String id;
        private final String name;
        /** null quer dizer "não participa"... ou "não foi carregado". Quem lê não tem como saber. */
        private final Loyalty loyalty;

        Customer(String id, String name, Loyalty loyalty) {
            this.id = id;
            this.name = name;
            this.loyalty = loyalty;
        }

        public String id() { return id; }
        public String name() { return name; }
        public Loyalty loyalty() { return loyalty; }
    }

    public record Carrier(String region, long rateCents) { }

    public static final class Metrics {
        private int closed;

        public void increment() {
            closed++;
        }

        public int closed() {
            return closed;
        }
    }

    /** Os cadastros. Todo find devolve null quando não acha. */
    public static final class Store {
        private final Map<String, Customer> customers = new HashMap<>();

        public Store() {
            for (CustomerData c : Sample.customers()) {
                customers.put(c.id(), new Customer(c.id(), c.name(), c.member() ? new Loyalty(c.points()) : null));
            }
        }

        public Coupon findCoupon(String code) {
            CouponData d = code == null ? null : Sample.COUPONS.get(code);
            return d == null ? null : new Coupon(d);
        }

        public Customer findCustomer(String id) {
            return id == null ? null : customers.get(id);
        }

        /** Versão "leve" para jobs em lote: não carrega a fidelidade, que mora em outra tabela. */
        public Customer findCustomerLight(String id) {
            Customer c = customers.get(id);
            return new Customer(c.id(), c.name(), null);
        }

        public Carrier carrierFor(String region) {
            Long rate = Sample.RATES.get(region);
            return rate == null ? null : new Carrier(region, rate);
        }
    }
}
