package designpatterns.architecture.datamapper.after;

import designpatterns.architecture.datamapper.Database;

import java.util.Map;

/**
 * O mapper como era antes da migração (price em reais, double). No projeto real ele estaria no histórico do git;
 * aqui fica ao lado do novo para a demo comparar. A diferença inteira são os dois métodos de preço.
 */
public final class ProductMapperV1 extends ProductMapper {

    public ProductMapperV1(Database db) {
        super(db);
    }

    @Override
    protected long readPrice(Map<String, Object> row) {
        return Math.round(((Number) row.get("price")).doubleValue() * 100);   // sem a coluna: NullPointerException, na borda
    }

    @Override
    protected void writePrice(Product p, Map<String, Object> row) {
        row.put("price", p.priceCents() / 100.0);
    }
}
