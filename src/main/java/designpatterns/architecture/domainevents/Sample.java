package designpatterns.architecture.domainevents;

import java.util.ArrayList;
import java.util.List;

/**
 * Os 20 pedidos do dia (P-4001 a P-4020), sempre os mesmos, e o canal por onde cada um é pago:
 * múltiplos de 5 pelo admin (4), final 4 ou 9 pelo webhook do gateway (4), o resto pelo app (12).
 */
public final class Sample {

    private Sample() {
    }

    public record OrderData(String id, String customer, long totalCents) { }

    public static final List<OrderData> ORDERS = build();

    private static List<OrderData> build() {
        List<OrderData> out = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            out.add(new OrderData("P-" + (4000 + i), "cliente-" + (i % 7 + 1), 9_990 + (i * 7_331L) % 60_000));
        }
        return List.copyOf(out);
    }

    public static OrderData order(String id) {
        return ORDERS.stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow();
    }

    public static String channel(String id) {
        int i = Integer.parseInt(id.substring(2)) - 4000;
        return i % 5 == 0 ? "admin" : i % 5 == 4 ? "webhook" : "app";
    }
}
