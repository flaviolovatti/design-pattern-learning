package designpatterns.architecture.dto;

import java.util.List;

/**
 * A entidade pedido, do jeito que o ORM a entrega: mutável, com construtor vazio (para o binder),
 * cliente carregado junto, itens preguiçosos e campos que só a loja deveria ver (antifraude, notas internas).
 */
public final class Order {

    public enum Status { AGUARDANDO_PAGAMENTO, PAGO, ENVIADO, CANCELADO }

    private String id;
    private String placedAt;
    private Status status;
    private Customer customer;
    private String address;
    private Lazy<List<OrderItem>> items;
    private long discountCents;
    private long totalCents;
    private int itemCount;
    private int fraudScore;
    private String internalNotes;

    public Order() {
    }

    public Order(String id, String placedAt, Status status, Customer customer, String address, Lazy<List<OrderItem>> items,
                 long discountCents, long totalCents, int itemCount, int fraudScore, String internalNotes) {
        this.id = id;
        this.placedAt = placedAt;
        this.status = status;
        this.customer = customer;
        this.address = address;
        this.items = items;
        this.discountCents = discountCents;
        this.totalCents = totalCents;
        this.itemCount = itemCount;
        this.fraudScore = fraudScore;
        this.internalNotes = internalNotes;
    }

    public String id() { return id; }
    public String placedAt() { return placedAt; }
    public Status status() { return status; }
    public Customer customer() { return customer; }
    public String address() { return address; }
    public List<OrderItem> items() { return items.get(); }
    public long discountCents() { return discountCents; }
    public long totalCents() { return totalCents; }
    public int itemCount() { return itemCount; }
    public int fraudScore() { return fraudScore; }
    public String internalNotes() { return internalNotes; }

    public void setId(String id) { this.id = id; }
    public void setPlacedAt(String placedAt) { this.placedAt = placedAt; }
    public void setStatus(Status status) { this.status = status; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public void setAddress(String address) { this.address = address; }
    public void setDiscountCents(long discountCents) { this.discountCents = discountCents; }

    /** Define os itens e recalcula total e quantidade, descontando o que estiver em discountCents. */
    public void setItems(List<OrderItem> list) {
        this.items = Lazy.loaded(List.copyOf(list));
        this.itemCount = list.stream().mapToInt(OrderItem::qty).sum();
        this.totalCents = list.stream().mapToLong(i -> i.qty() * i.unitPriceCents()).sum() - discountCents;
    }
}
