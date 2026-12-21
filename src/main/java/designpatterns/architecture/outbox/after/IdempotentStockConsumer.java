package designpatterns.architecture.outbox.after;

import designpatterns.architecture.outbox.Inventory;
import designpatterns.architecture.outbox.Message;
import designpatterns.architecture.outbox.Order;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * O consumidor do estoque que aceita cópias: guarda o id de cada mensagem processada (a tabela
 * processed_messages do serviço de estoque, gravada na mesma transação local que a baixa) e ignora
 * o que já viu. Com isso, "pelo menos uma vez" vira "efeito uma vez".
 */
public final class IdempotentStockConsumer implements Consumer<Message> {

    private final Inventory inventory;
    private final Set<String> processed = new HashSet<>();
    private int ignored;

    public IdempotentStockConsumer(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public void accept(Message m) {
        if (processed.contains(m.id())) {
            ignored++;
            return;
        }
        inventory.reserve(m.aggregateId(), Order.parse(m.payload()));
        processed.add(m.id());
    }

    public int ignored() {
        return ignored;
    }
}
