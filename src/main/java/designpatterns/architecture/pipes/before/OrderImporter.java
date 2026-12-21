package designpatterns.architecture.pipes.before;

import designpatterns.architecture.pipes.Catalog;
import designpatterns.architecture.pipes.FreightService;
import designpatterns.architecture.pipes.OrderStore;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Antes: um método só, num laço, faz tudo: separa os campos, valida, normaliza, cota o frete,
 * deduplica e grava. A ordem das etapas está implícita nas linhas do laço, e uma exceção em
 * qualquer uma delas derruba o arquivo inteiro com o que já foi gravado.
 */
public class OrderImporter {

    protected final Catalog catalog;
    protected final FreightService freight;
    protected final OrderStore store;

    public OrderImporter(Catalog catalog, FreightService freight, OrderStore store) {
        this.catalog = catalog;
        this.freight = freight;
        this.store = store;
    }

    /** Recebe o arquivo inteiro já em memória. Devolve quantas linhas gravou. */
    public int importFile(List<String> lines) {
        Set<String> seen = new HashSet<>();
        int written = 0;
        for (String line : lines) {
            String[] f = line.split(";");
            String id = f[0];
            String sku = f[1];
            int qty = Integer.parseInt(f[2]);                        // linha truncada: f[2] não existe
            double value = Double.parseDouble(f[3].replace(",", "."));
            String cep = f[4].replace("-", "");
            if (!cep.matches("\\d{8}")) {
                continue;                                            // descartada em silêncio, sem contar
            }
            if (!catalog.has(sku)) {
                continue;                                            // idem
            }
            long shipping = freight.quoteCents(cep, qty);            // cota o frete antes de saber se é repetida
            if (!seen.add(id)) {
                continue;
            }
            store.insert(new OrderStore.Row(id, sku, qty, Math.round(value * 100), cep.substring(0, 5) + "-" + cep.substring(5), shipping));
            written++;
        }
        return written;
    }
}
