package designpatterns.principles.isp;

/** Um pedido feito num marketplace, do jeito que a API dele devolve. */
public record MarketOrder(String id, String channel, long totalCents) {
}
