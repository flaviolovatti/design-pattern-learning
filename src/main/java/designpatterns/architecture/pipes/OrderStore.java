package designpatterns.architecture.pipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A tabela de pedidos importados. {@code insert} acrescenta sempre (o before);
 * {@code upsert} substitui pelo id do pedido, então reprocessar o mesmo arquivo não duplica.
 */
public final class OrderStore {

    public record Row(String id, String sku, int qty, long cents, String cep, long freightCents) { }

    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>();

    public void insert(Row row) {
        rows.add(row);
        index.putIfAbsent(row.id(), rows.size() - 1);
    }

    public void upsert(Row row) {
        Integer at = index.get(row.id());
        if (at == null) {
            insert(row);
        } else {
            rows.set(at, row);
        }
    }

    public int size() {
        return rows.size();
    }

    /** Linhas gravadas a mais: mesmo pedido mais de uma vez. */
    public int duplicates() {
        return rows.size() - index.size();
    }

    public List<Row> rows() {
        return List.copyOf(rows);
    }
}
