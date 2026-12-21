package designpatterns.architecture.dto;

import java.util.List;

/**
 * Cliente. A lista de pedidos aponta de volta para os pedidos, e cada pedido aponta para o cliente:
 * o ciclo que um serializador ingênuo percorre até estourar a pilha.
 */
public final class Customer {

    private final String id;
    private final String name;
    private final String email;
    private final String cpf;
    private final String passwordHash;
    private Lazy<List<Order>> orders;

    public Customer(String id, String name, String email, String cpf, String passwordHash) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.cpf = cpf;
        this.passwordHash = passwordHash;
    }

    void orders(Lazy<List<Order>> orders) {
        this.orders = orders;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String email() { return email; }
    public String cpf() { return cpf; }
    public String passwordHash() { return passwordHash; }
    public List<Order> orders() { return orders.get(); }
}
