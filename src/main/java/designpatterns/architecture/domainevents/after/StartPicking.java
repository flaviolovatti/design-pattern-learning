package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** Logística: pedido pago entra na fila de separação do CD. */
public final class StartPicking implements EventHandler<OrderPaid> {

    private final Store.Warehouse warehouse;

    public StartPicking(Store.Warehouse warehouse) {
        this.warehouse = warehouse;
    }

    @Override
    public void handle(OrderPaid e) {
        warehouse.pick(e.orderId());
    }
}
