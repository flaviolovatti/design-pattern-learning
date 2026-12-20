package designpatterns.behavioral.iterator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Uma API remota de pedidos, simulada em memória, que conta as requisições.
 *
 * <p>Oferece as duas formas de paginação que APIs reais oferecem:
 * <ul>
 *   <li>{@link #page(int, int)}: por offset ("pule 100, me dê 50"). Simples, mas a posição muda se chegarem
 *       pedidos novos no meio da leitura.</li>
 *   <li>{@link #pageBefore(String, int)}: por cursor ("me dê 50 mais antigos que P-1181"). A posição é um pedido,
 *       não um número, e não se move.</li>
 * </ul>
 * A ordem é sempre do mais novo para o mais antigo, como em qualquer tela de pedidos.
 */
public final class OrdersApi {

    private final List<Order> newestFirst = new ArrayList<>();
    private final Map<Integer, Runnable> afterRequest = new HashMap<>();
    private int nextNumber = 1001;
    private int requests;

    /** Uma API com {@code n} pedidos, de P-1001 (o mais antigo) a P-(1000+n). */
    public static OrdersApi withOrders(int n) {
        OrdersApi api = new OrdersApi();
        api.arrive(n);
        return api;
    }

    /** Chegam {@code n} pedidos novos: entram no topo da lista. */
    public void arrive(int n) {
        for (int k = 0; k < n; k++) {
            int i = nextNumber++;
            String status = i % 7 == 0 ? "CANCELADO" : i % 5 == 0 ? "PENDENTE" : "PAGO";
            newestFirst.add(0, new Order("P-" + i, "cliente " + (i % 37), status, 5_000 + (i * 7_919L) % 150_000));
        }
    }

    /** Executa {@code action} logo depois da requisição número {@code n} (para simular pedidos chegando no meio). */
    public void afterRequest(int n, Runnable action) {
        afterRequest.put(n, action);
    }

    /** Paginação por offset. */
    public Page page(int offset, int size) {
        List<Order> items = slice(offset, size);
        tick();
        return new Page(items, null);
    }

    /** Paginação por cursor: os {@code size} pedidos mais antigos que {@code cursor} ({@code null} = do topo). */
    public Page pageBefore(String cursor, int size) {
        int start = 0;
        if (cursor != null) {
            start = newestFirst.stream().map(Order::id).toList().indexOf(cursor) + 1;
            if (start == 0) throw new IllegalArgumentException("cursor desconhecido: " + cursor);
        }
        List<Order> items = slice(start, size);
        boolean more = start + items.size() < newestFirst.size();
        tick();
        return new Page(items, more && !items.isEmpty() ? items.get(items.size() - 1).id() : null);
    }

    public int requests() {
        return requests;
    }

    public void resetRequests() {
        requests = 0;
    }

    public int size() {
        return newestFirst.size();
    }

    private List<Order> slice(int from, int size) {
        if (from >= newestFirst.size()) return List.of();
        return List.copyOf(newestFirst.subList(from, Math.min(from + size, newestFirst.size())));
    }

    private void tick() {
        requests++;
        Runnable r = afterRequest.remove(requests);
        if (r != null) r.run();
    }
}
