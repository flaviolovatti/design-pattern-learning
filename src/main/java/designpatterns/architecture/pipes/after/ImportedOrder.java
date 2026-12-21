package designpatterns.architecture.pipes.after;

/** O pedido normalizado: quantidade e valor como números, CEP no formato NNNNN-NNN. */
public record ImportedOrder(String id, String sku, int qty, long cents, String cep) { }
