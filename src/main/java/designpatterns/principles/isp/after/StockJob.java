package designpatterns.principles.isp.after;

import java.util.List;
import java.util.Map;

/** Envia o estoque da loja para os canais que recebem estoque. Enxerga 1 método. */
public final class StockJob {

    public int run(List<? extends StockSync> channels, Map<String, Integer> stock) {
        int calls = 0;
        for (StockSync c : channels) {
            for (Map.Entry<String, Integer> e : stock.entrySet()) {
                c.syncStock(e.getKey(), e.getValue());
                calls++;
            }
        }
        return calls;
    }
}
