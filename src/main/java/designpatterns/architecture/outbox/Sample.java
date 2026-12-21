package designpatterns.architecture.outbox;

import java.util.ArrayList;
import java.util.List;

/**
 * 200 pedidos determinísticos (P-1001 a P-1200) e o plano de falhas, sempre o mesmo:
 * <ul>
 *   <li>o processo cai entre as duas escritas nos pedidos com i % 25 == 7 (8 pedidos);</li>
 *   <li>a transação falha no último passo (pontos de fidelidade) nos pedidos com i % 40 == 13 (5 pedidos);</li>
 *   <li>o broker grava a mensagem mas a confirmação se perde na 1ª tentativa nos pedidos com i % 20 == 3 (10 pedidos).</li>
 * </ul>
 * O P-1150 tem 40 linhas (uma compra de material de escritório), útil para o limite de tamanho do moderno.
 */
public final class Sample {

    private Sample() {
    }

    public static final int ORDERS = 200;
    public static final int SKUS = 10;
    public static final int INITIAL_STOCK = 1_000;

    public static List<Order> orders() {
        List<Order> out = new ArrayList<>();
        for (int i = 1; i <= ORDERS; i++) {
            int n = i == 150 ? 40 : 1 + i % 3;
            List<Order.Line> lines = new ArrayList<>();
            long total = 0;
            for (int j = 1; j <= n; j++) {
                int sku = 1 + (i * 7 + j) % SKUS;
                int qty = 1 + (i + j) % 3;
                lines.add(new Order.Line("SKU-" + sku, qty));
                total += qty * (2_990L + sku * 1_000L);
            }
            out.add(new Order(i, "P-" + (1000 + i), "cliente-" + (1 + i % 37), lines, total));
        }
        return out;
    }

    public static boolean crashes(Order o) {
        return o.index() % 25 == 7;
    }

    public static boolean failsInTx(Order o) {
        return o.index() % 40 == 13;
    }

    public static boolean ackLost(Order o) {
        return o.index() % 20 == 3;
    }

    /** O mesmo plano, a partir do id do pedido que vai no evento ("P-1003" → índice 3). */
    public static boolean ackLost(String orderId) {
        return (Integer.parseInt(orderId.substring(2)) - 1000) % 20 == 3;
    }
}
