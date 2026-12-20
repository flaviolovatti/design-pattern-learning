package designpatterns.architecture.ports;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** O banco de mentira: tabela de produtos (preço e estoque), tabela de pedidos e o log de cada SQL. */
public final class Database {

    private final Map<String, Integer> stock = Catalog.initialStock();
    private final List<String> orders = new ArrayList<>();
    private final List<String> log = new ArrayList<>();

    public int selectStock(String sku) {
        log.add("SELECT estoque FROM produtos WHERE sku = '" + sku + "'");
        return stock.getOrDefault(sku, 0);
    }

    public long selectPrice(String sku) {
        log.add("SELECT preco FROM produtos WHERE sku = '" + sku + "'");
        return Catalog.PRODUCTS.get(sku).priceCents();
    }

    public void updateStock(String sku, int delta) {
        log.add("UPDATE produtos SET estoque = estoque + " + delta + " WHERE sku = '" + sku + "'");
        stock.merge(sku, delta, Integer::sum);
    }

    public String insertOrder(String customer, long totalCents) {
        String id = "P-" + (101 + orders.size());
        log.add("INSERT INTO pedidos VALUES ('" + id + "', '" + customer + "', " + totalCents + ")");
        orders.add(id);
        return id;
    }

    /** Só para a demo mostrar o estado da prateleira, sem contar como consulta. */
    public int stock(String sku) {
        return stock.getOrDefault(sku, 0);
    }

    public List<String> orders() {
        return List.copyOf(orders);
    }

    public int statements() {
        return log.size();
    }
}
