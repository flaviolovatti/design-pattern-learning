package designpatterns.architecture.outbox;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Confere os dois lados depois da rodada: o que o banco de pedidos diz que foi pago
 * contra o que o estoque baixou. Órfão: pago e nunca baixado. Fantasma: baixado e nunca pago.
 * Em dobro: pago e baixado mais de uma vez.
 */
public final class Audit {

    private Audit() {
    }

    /**
     * {@code unitsNotReserved}: unidades vendidas que o estoque não baixou (dos órfãos).
     * {@code unitsWronglyReserved}: unidades baixadas sem venda (fantasmas e baixas repetidas).
     */
    public record Report(int paid, int orphans, int ghosts, int doubled, int unitsNotReserved, int unitsWronglyReserved,
                         List<String> orphanIds, List<String> ghostIds, List<String> doubledIds) {
        public boolean consistent() {
            return orphans == 0 && ghosts == 0 && doubled == 0;
        }
    }

    public static Report of(Database db, Inventory inv, List<Order> all) {
        Set<String> paid = db.select("orders", r -> "PAGO".equals(r.get("status")), (a, b) -> 0).stream()
                .map(r -> (String) r.get("id")).collect(Collectors.toSet());
        List<String> orphans = all.stream().map(Order::id).filter(id -> paid.contains(id) && inv.timesApplied(id) == 0).toList();
        List<String> ghosts = all.stream().map(Order::id).filter(id -> !paid.contains(id) && inv.timesApplied(id) > 0).toList();
        List<String> doubled = all.stream().map(Order::id).filter(id -> paid.contains(id) && inv.timesApplied(id) > 1).toList();
        int notReserved = 0;
        int wrong = 0;
        for (Order o : all) {
            int times = inv.timesApplied(o.id());
            boolean isPaid = paid.contains(o.id());
            if (isPaid && times == 0) {
                notReserved += o.units();
            } else if (!isPaid) {
                wrong += times * o.units();
            } else {
                wrong += (times - 1) * o.units();
            }
        }
        return new Report(paid.size(), orphans.size(), ghosts.size(), doubled.size(), notReserved, wrong,
                orphans, ghosts, doubled);
    }
}
