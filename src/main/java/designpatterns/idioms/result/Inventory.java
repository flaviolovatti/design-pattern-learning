package designpatterns.idioms.result;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Estoque de mentira: reservar tira do disponível e põe em "reservado"; confirmar (pedido pago) baixa a reserva;
 * liberar devolve. O que fica em held() depois de um fluxo terminado são unidades presas.
 */
public final class Inventory {

    private final Map<String, Integer> available = new LinkedHashMap<>();
    private final Map<String, Integer> held = new LinkedHashMap<>();
    private boolean down;

    public Inventory put(String sku, int qty) {
        available.put(sku, qty);
        return this;
    }

    public int available(String sku) {
        check();
        return available.getOrDefault(sku, 0);
    }

    public void reserve(String sku, int qty) {
        check();
        available.merge(sku, -qty, Integer::sum);
        held.merge(sku, qty, Integer::sum);
    }

    public void release(String sku, int qty) {
        available.merge(sku, qty, Integer::sum);
        held.merge(sku, -qty, Integer::sum);
    }

    public void confirm(String sku, int qty) {
        held.merge(sku, -qty, Integer::sum);
    }

    /** Unidades reservadas e ainda não pagas. */
    public int held() {
        return held.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    private void check() {
        if (down) {
            throw new InfraException("conexão com o banco de estoque recusada");
        }
    }
}
