package designpatterns.architecture.aggregate;

import static designpatterns.common.Console.brl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Confere as quatro invariantes do pedido numa foto do estado, sem saber qual modelo a produziu.
 * <ul>
 *   <li>I1 quantidade: cada item tem de 1 a 5 unidades;</li>
 *   <li>I2 total: o total gravado é a soma dos itens menos o desconto;</li>
 *   <li>I3 cupom: só vale com o subtotal mínimo, e nunca desconta mais que o subtotal;</li>
 *   <li>I4 pago é final: depois do pagamento, itens e desconto não mudam.</li>
 * </ul>
 */
public final class Audit {

    public static final int MAX_PER_PRODUCT = 5;

    private Audit() {
    }

    public record Line(String name, int qty, long unitCents) {
        long cents() {
            return qty * unitCents;
        }
    }

    public record Snapshot(String status, List<Line> lines, Coupon coupon, long discountCents, long storedTotalCents, long chargedCents) {

        public Snapshot {
            lines = List.copyOf(lines);
        }

        public long subtotal() {
            return lines.stream().mapToLong(Line::cents).sum();
        }

        /** O que as regras mandam cobrar: o subtotal menos o desconto de um cupom que ainda vale. */
        public long ruleTotal() {
            return coupon != null && coupon.validFor(subtotal()) ? subtotal() - coupon.offCents() : subtotal();
        }
    }

    public static List<String> check(Snapshot now, Snapshot atPayment) {
        List<String> v = new ArrayList<>();
        for (Line l : now.lines()) {
            if (l.qty() < 1 || l.qty() > MAX_PER_PRODUCT) {
                v.add("I1 " + l.name() + " com " + l.qty() + " unidades (o limite é de 1 a " + MAX_PER_PRODUCT + ")");
            }
        }
        long expected = now.subtotal() - now.discountCents();
        if (now.storedTotalCents() != expected) {
            v.add("I2 total gravado " + brl(now.storedTotalCents()) + ", itens − desconto = " + brl(expected));
        }
        if (now.coupon() != null && now.subtotal() < now.coupon().minCents()) {
            v.add("I3 cupom " + now.coupon().code() + " valendo com subtotal " + brl(now.subtotal())
                    + " (mínimo " + brl(now.coupon().minCents()) + ")");
        }
        if (now.discountCents() > now.subtotal()) {
            v.add("I3 desconto de " + brl(now.discountCents()) + " maior que o subtotal " + brl(now.subtotal()));
        }
        if (atPayment != null && (!now.lines().equals(atPayment.lines()) || now.discountCents() != atPayment.discountCents())) {
            v.add("I4 pedido PAGO mudou depois do pagamento: " + diff(atPayment.lines(), now.lines()));
        }
        return v;
    }

    private static String diff(List<Line> before, List<Line> after) {
        Map<String, Integer> was = new LinkedHashMap<>();
        before.forEach(l -> was.put(l.name(), l.qty()));
        List<String> out = new ArrayList<>();
        for (Line l : after) {
            Integer q = was.remove(l.name());
            if (q == null) {
                out.add("+" + l.qty() + "× " + l.name());
            } else if (q != l.qty()) {
                out.add(l.name() + " " + q + " → " + l.qty());
            }
        }
        was.keySet().forEach(name -> out.add("−" + name));
        return out.isEmpty() ? "desconto mudou" : String.join(", ", out);
    }
}
