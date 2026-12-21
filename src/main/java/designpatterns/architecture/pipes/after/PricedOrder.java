package designpatterns.architecture.pipes.after;

import designpatterns.architecture.pipes.OrderStore;

/** O pedido com o frete cotado, pronto para gravar. */
public record PricedOrder(ImportedOrder order, long freightCents) {

    public OrderStore.Row toRow() {
        return new OrderStore.Row(order.id(), order.sku(), order.qty(), order.cents(), order.cep(), freightCents);
    }
}
