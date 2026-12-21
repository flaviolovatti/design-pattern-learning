package designpatterns.idioms.nullobject;

/** Um pedido fechado, igual nas três versões, para comparar os números lado a lado. */
public record Closed(String id, long subtotalCents, long discountCents, long freightCents, long totalCents,
                     long points, String receipt) {
}
