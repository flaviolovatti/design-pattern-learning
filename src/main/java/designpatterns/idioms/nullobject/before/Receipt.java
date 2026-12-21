package designpatterns.idioms.nullobject.before;

import designpatterns.idioms.nullobject.before.Model.Coupon;
import designpatterns.idioms.nullobject.before.Model.Customer;

import static designpatterns.common.Console.brl;

/** O texto do comprovante: mais quatro perguntas "isso existe?". */
public final class Receipt {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 4;

    private Receipt() {
    }

    public static String text(Customer c, Coupon coupon, long points, long total) {
        String who = c != null ? c.name() : "visitante";
        String couponLine = coupon != null ? " · cupom " + coupon.label() : "";
        String pointsLine = c != null && c.loyalty() != null ? " · +" + points + " pontos" : "";
        return who + " · " + brl(total) + couponLine + pointsLine;
    }
}
