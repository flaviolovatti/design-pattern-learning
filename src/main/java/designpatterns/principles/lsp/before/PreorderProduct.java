package designpatterns.principles.lsp.before;

/**
 * Pré-venda: o sistema do fornecedor só aceita uma unidade por chamada (pré-condição mais forte),
 * e o lote é conferido "depois", então a reserva sempre diz que deu certo (pós-condição mais fraca).
 */
public class PreorderProduct extends Product {

    public PreorderProduct(String sku, String name, long priceCents, int weightGrams, int batch) {
        super(sku, name, priceCents, weightGrams, batch);
    }

    @Override
    public boolean reserveStock(int qty) {
        if (qty != 1) {
            throw new IllegalArgumentException("pré-venda: uma unidade por vez");
        }
        return true;   // o fornecedor confere o lote depois; o estoque aqui não muda
    }
}
