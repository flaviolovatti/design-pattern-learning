package designpatterns.idioms.nullobject.after;

import designpatterns.idioms.nullobject.Sample;
import designpatterns.idioms.nullobject.Sample.CouponData;
import designpatterns.idioms.nullobject.Sample.CustomerData;

import java.util.HashMap;
import java.util.Map;

/**
 * Os cadastros. Nenhum find devolve null: a ausência com comportamento neutro vira objeto nulo
 * (cupom, visitante); a ausência que é erro (região sem transportadora) falha alto.
 */
public class Store {

    private final Map<String, Customer> customers = new HashMap<>();

    public Store() {
        for (CustomerData c : Sample.customers()) {
            customers.put(c.id(), new Customer(c.id(), c.name(), c.member() ? new Loyalty.Account(c.points()) : Loyalty.NONE));
        }
    }

    public Coupon findCoupon(String code) {
        CouponData d = code == null ? null : Sample.COUPONS.get(code);
        if (d == null) {
            return Coupon.NONE;
        }
        return d.percent() > 0 ? new Coupon.Percent(d.code(), d.percent()) : new Coupon.Fixed(d.code(), d.fixedCents());
    }

    public Customer findCustomer(String id) {
        return id == null ? Customer.guest() : customers.get(id);
    }

    /** Versão "leve" para jobs em lote: a fidelidade vem como NOT_LOADED, que falha se alguém usar. */
    public Customer findCustomerLight(String id) {
        Customer c = customers.get(id);
        return new Customer(c.id(), c.name(), Loyalty.NOT_LOADED);
    }

    /** Região sem transportadora não tem comportamento neutro: não existe "frete nenhum". Falha alto. */
    public Carrier carrierFor(String region) {
        Long rate = Sample.RATES.get(region);
        if (rate == null) {
            throw new IllegalStateException("ainda não entregamos em " + region);
        }
        return new Carrier.Table(region, rate);
    }
}
