package designpatterns.architecture.pipes.after;

/** A linha separada em campos, ainda como texto. */
public record RawOrder(String id, String sku, String qty, String value, String cep) { }
