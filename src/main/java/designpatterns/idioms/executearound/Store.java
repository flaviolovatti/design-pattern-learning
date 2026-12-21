package designpatterns.idioms.executearound;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O "banco" da demo: status dos pedidos, estoque por centro de distribuição e um relógio simulado
 * que anda 15 ms a cada comando (para medir tempo sem depender da máquina).
 */
public final class Store {

    private final Map<String, Sample.Status> orders = new LinkedHashMap<>();
    private final Map<String, Integer> stock = new LinkedHashMap<>();
    private final Map<String, Boolean> active = new LinkedHashMap<>();
    private long clockMs;

    void putOrder(String id, Sample.Status s) {
        orders.put(id, s);
    }

    void putStock(String cd, int qty, boolean isActive) {
        stock.put(cd, qty);
        active.put(cd, isActive);
    }

    Sample.Status status(String id) {
        return orders.get(id);
    }

    void setStatus(String id, Sample.Status s) {
        orders.put(id, s);
    }

    void addStock(String cd, int delta) {
        stock.merge(cd, delta, Integer::sum);
    }

    boolean isActive(String cd) {
        return active.getOrDefault(cd, false);
    }

    public int stock(String cd) {
        return stock.getOrDefault(cd, 0);
    }

    public int totalStock() {
        return stock.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Map<String, Integer> stockView() {
        return Map.copyOf(stock);
    }

    void tick() {
        clockMs += 15;
    }

    public long clockMs() {
        return clockMs;
    }
}
