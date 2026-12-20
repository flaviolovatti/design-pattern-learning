package designpatterns.architecture.ports.after.core;

import java.util.Map;

/** Porta de saída: guardar o pedido e devolver o número dele. */
public interface OrderStore {

    String save(String customer, long totalCents, Map<String, Integer> items);
}
