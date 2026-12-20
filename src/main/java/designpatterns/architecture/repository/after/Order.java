package designpatterns.architecture.repository.after;

import java.util.List;

/**
 * O agregado: o pedido com os itens, o status como enum e as regras de mudança.
 * Ninguém muda o status de fora; quem quer cancelar chama cancel().
 */
public final class Order {

    public enum Status { PAGO, ENVIADO, CANCELADO }

    public record Item(String sku, int qty, long priceCents) { }

    private final String id;
    private final String customer;
    private final List<Item> items;
    private Status status;
    private String address;

    public Order(String id, String customer, Status status, List<Item> items, String address) {
        this.id = id;
        this.customer = customer;
        this.status = status;
        this.items = List.copyOf(items);
        this.address = address;
    }

    public void cancel() {
        if (status == Status.ENVIADO) {
            throw new IllegalStateException(id + " já foi enviado: abra uma devolução");
        }
        status = Status.CANCELADO;
    }

    public void changeAddress(String newAddress) {
        if (status != Status.PAGO) {
            throw new IllegalStateException(id + " está " + status + ": endereço não pode mudar");
        }
        address = newAddress;
    }

    public long totalCents() {
        return items.stream().mapToLong(i -> i.qty() * i.priceCents()).sum();
    }

    public String id() { return id; }
    public String customer() { return customer; }
    public Status status() { return status; }
    public List<Item> items() { return items; }
    public String address() { return address; }
}
