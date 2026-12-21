package designpatterns.principles.lsp.after;

/**
 * Itens com estoque contado. Pré-condição: qty ≥ 1, qualquer valor.
 * Pós-condição: true e available() cai qty, ou false e nada muda.
 */
public interface Reservable extends Sellable {

    int available();

    boolean reserve(int qty);
}
