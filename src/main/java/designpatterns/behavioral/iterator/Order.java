package designpatterns.behavioral.iterator;

/** Um pedido como a API de pedidos devolve. Compartilhado pelas três versões. */
public record Order(String id, String customer, String status, long totalCents) {
}
