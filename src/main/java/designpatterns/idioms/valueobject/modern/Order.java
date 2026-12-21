package designpatterns.idioms.valueobject.modern;

import designpatterns.idioms.valueobject.modern.Values.Item;

import java.util.ArrayList;
import java.util.List;

/**
 * Para contraste: uma entidade. Tem identidade (o id), muda ao longo do tempo
 * e é igual a outra só quando o id é o mesmo, não quando o conteúdo é o mesmo.
 */
public final class Order {

    private final String id;
    private final List<Item> items = new ArrayList<>();

    public Order(String id) {
        this.id = id;
    }

    public Order add(Item item) {
        items.add(item);
        return this;
    }

    public String id() {
        return id;
    }

    public List<Item> items() {
        return List.copyOf(items);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Order other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
