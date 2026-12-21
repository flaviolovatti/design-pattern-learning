package designpatterns.architecture.outbox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O serviço de estoque, do outro lado do broker: 10 SKUs com 1.000 unidades cada. Para a auditoria,
 * lembra quantas vezes baixou o estoque de cada pedido (o serviço de verdade não saberia dizer).
 */
public final class Inventory {

    private final Map<String, Integer> stock = new LinkedHashMap<>();
    private final Map<String, Integer> applied = new LinkedHashMap<>();
    private int invoices;

    public Inventory() {
        for (int s = 1; s <= Sample.SKUS; s++) {
            stock.put("SKU-" + s, Sample.INITIAL_STOCK);
        }
    }

    public void reserve(String orderId, List<Order.Line> lines) {
        lines.forEach(l -> stock.merge(l.sku(), -l.qty(), Integer::sum));
        applied.merge(orderId, 1, Integer::sum);
    }

    /** O serviço de nota fiscal do moderno, só para contar. */
    public void invoice() {
        invoices++;
    }

    public int timesApplied(String orderId) {
        return applied.getOrDefault(orderId, 0);
    }

    public Map<String, Integer> appliedByOrder() {
        return Map.copyOf(applied);
    }

    public int totalStock() {
        return stock.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int invoices() {
        return invoices;
    }
}
