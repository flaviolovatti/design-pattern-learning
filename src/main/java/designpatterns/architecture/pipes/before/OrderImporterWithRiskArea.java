package designpatterns.architecture.pipes.before;

import designpatterns.architecture.pipes.Catalog;
import designpatterns.architecture.pipes.FreightService;
import designpatterns.architecture.pipes.OrderStore;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A etapa nova "bloquear CEP de área de risco (05500 a 05599)", posta no laço logo depois do split.
 * Quem a escreveu não sabia que a validação do CEP vinha mais abaixo: o parseInt estoura
 * na primeira linha com letra no CEP, que antes era descartada em silêncio.
 */
public class OrderImporterWithRiskArea extends OrderImporter {

    public OrderImporterWithRiskArea(Catalog catalog, FreightService freight, OrderStore store) {
        super(catalog, freight, store);
    }

    @Override
    public int importFile(List<String> lines) {
        Set<String> seen = new HashSet<>();
        int written = 0;
        for (String line : lines) {
            String[] f = line.split(";");
            int region = Integer.parseInt(f[4].substring(0, 5));     // etapa nova: "10O93" → NumberFormatException
            if (region >= 5_500 && region <= 5_599) {
                continue;
            }
            String id = f[0];
            String sku = f[1];
            int qty = Integer.parseInt(f[2]);
            double value = Double.parseDouble(f[3].replace(",", "."));
            String cep = f[4].replace("-", "");
            if (!cep.matches("\\d{8}")) {
                continue;
            }
            if (!catalog.has(sku)) {
                continue;
            }
            long shipping = freight.quoteCents(cep, qty);
            if (!seen.add(id)) {
                continue;
            }
            store.insert(new OrderStore.Row(id, sku, qty, Math.round(value * 100), cep.substring(0, 5) + "-" + cep.substring(5), shipping));
            written++;
        }
        return written;
    }
}
