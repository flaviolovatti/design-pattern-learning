package designpatterns.idioms.nullobject.after;

import static designpatterns.common.Console.brl;

/** O comprovante: cada objeto sabe o que escrever, inclusive quando não há nada a escrever. */
public final class Receipt {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 0;

    private Receipt() {
    }

    public static String text(Customer c, Coupon coupon, long points, long total) {
        return c.name() + " · " + brl(total) + coupon.receiptLine() + c.loyalty().receiptLine(points);
    }
}
