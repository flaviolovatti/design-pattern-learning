package designpatterns.principles.srp;

import java.util.ArrayList;
import java.util.List;

/**
 * Os dados de entrada da demo: 200 pedidos fechados no dia (P-3001 a P-3200), de 1 a 3 linhas cada.
 * Um pedido a cada quatro usou o cupom de 10%, aplicado linha a linha. Os preços já incluem o ICMS de 18%,
 * como no varejo brasileiro: o valor cobrado é a soma das linhas menos o cupom.
 */
public final class Sample {

    private Sample() {
    }

    /** Uma linha crua, como veio do checkout. */
    public record RawLine(String sku, int qty, long priceCents, long couponCents) { }

    /** Um pedido cru, como veio do checkout. */
    public record RawOrder(String id, String customer, String email, List<RawLine> lines) { }

    public static final int ORDERS = 200;

    public static List<RawOrder> orders() {
        List<RawOrder> out = new ArrayList<>();
        for (int i = 1; i <= ORDERS; i++) {
            List<RawLine> lines = new ArrayList<>();
            int n = 1 + i % 3;
            for (int j = 1; j <= n; j++) {
                int qty = 1 + (i + j) % 3;
                long price = 1_990 + (i * j * 2_377L) % 25_000;
                long coupon = i % 4 == 0 ? qty * price * 10 / 100 : 0;
                lines.add(new RawLine("SKU-" + (100 + (i * 7 + j) % 60), qty, price, coupon));
            }
            String customer = "cliente-" + (i % 37 + 1);
            out.add(new RawOrder("P-" + (3000 + i), customer, customer + "@exemplo.com", List.copyOf(lines)));
        }
        return out;
    }

    /** O que o gateway de pagamento cobrou de fato: a verdade contra a qual os relatórios são conferidos. */
    public static long chargedByGateway(RawOrder o) {
        return o.lines().stream().mapToLong(l -> l.qty() * l.priceCents() - l.couponCents()).sum();
    }
}
