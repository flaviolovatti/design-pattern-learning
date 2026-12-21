package designpatterns.architecture.outbox.before;

import designpatterns.architecture.outbox.Inventory;
import designpatterns.architecture.outbox.Message;
import designpatterns.architecture.outbox.Order;

import java.util.function.Consumer;

/** O consumidor do estoque que confia que cada mensagem chega uma vez só: baixa sempre. */
public final class NaiveStockConsumer implements Consumer<Message> {

    private final Inventory inventory;

    public NaiveStockConsumer(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public void accept(Message m) {
        inventory.reserve(m.aggregateId(), Order.parse(m.payload()));
    }
}
