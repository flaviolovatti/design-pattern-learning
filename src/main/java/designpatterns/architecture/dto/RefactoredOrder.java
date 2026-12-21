package designpatterns.architecture.dto;

import java.util.List;

/**
 * A mesma entidade depois de um refactor da sprint seguinte: placedAt virou createdAt e status virou state,
 * nomes melhores para o time do back-end. Nada mudou para o negócio; só os nomes dos campos.
 */
public final class RefactoredOrder {

    private final String id;
    private final String createdAt;
    private final Order.Status state;
    private final Customer customer;
    private final String address;
    private final Lazy<List<OrderItem>> items;
    private final long discountCents;
    private final long totalCents;
    private final int itemCount;
    private final int fraudScore;
    private final String internalNotes;

    private RefactoredOrder(Order o, Lazy<List<OrderItem>> items) {
        this.id = o.id();
        this.createdAt = o.placedAt();
        this.state = o.status();
        this.customer = o.customer();
        this.address = o.address();
        this.items = items;
        this.discountCents = o.discountCents();
        this.totalCents = o.totalCents();
        this.itemCount = o.itemCount();
        this.fraudScore = o.fraudScore();
        this.internalNotes = o.internalNotes();
    }

    /** Converte sem carregar os itens: o preguiçoso continua preguiçoso. */
    public static RefactoredOrder from(Order o) {
        return new RefactoredOrder(o, Lazy.of(o::items));
    }

    public String id() { return id; }
    public String createdAt() { return createdAt; }
    public Order.Status state() { return state; }
    public Customer customer() { return customer; }
    public String address() { return address; }
    public List<OrderItem> items() { return items.get(); }
    public long discountCents() { return discountCents; }
    public long totalCents() { return totalCents; }
    public int itemCount() { return itemCount; }
}
