package designpatterns.integration.router;

/** A mensagem do cenário: um pedido da loja. */
public record Pedido(String id, String tipo, long valor, String pais) {
}
