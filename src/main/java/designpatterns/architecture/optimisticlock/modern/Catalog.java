package designpatterns.architecture.optimisticlock.modern;

import designpatterns.architecture.optimisticlock.Database;

import java.util.function.UnaryOperator;

/**
 * O repositório do catálogo com o lock otimista embutido e o conflito como valor.
 */
public final class Catalog {

    /** Um ajuste automático aplicado depois de {@code attempts} tentativas. */
    public record Adjusted(Product product, int attempts) { }

    private final Database db;

    public Catalog(Database db) {
        this.db = db;
    }

    public Product find(String sku) {
        return Product.of(db.select(sku));
    }

    public SaveResult save(Product yours) {
        if (db.updateIfVersion(yours.toRow(), yours.version()) == 1) {
            return new SaveResult.Saved(yours.withVersion(yours.version() + 1));
        }
        return new SaveResult.Conflict(Product.of(db.peek(yours.sku())), yours);
    }

    /**
     * Retry automático, só para mudanças que podem ser recalculadas a partir do estado atual: relê, aplica a
     * mesma função de novo e tenta outra vez. Serve para "estoque menos 3". Não serve para a edição de uma
     * pessoa, que foi decidida olhando uma versão que não existe mais.
     */
    public Adjusted update(String sku, UnaryOperator<Product> change, int maxAttempts) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Product current = find(sku);
            if (save(change.apply(current)) instanceof SaveResult.Saved(Product saved)) {
                return new Adjusted(saved, attempt);
            }
        }
        throw new IllegalStateException("desisti depois de " + maxAttempts + " conflitos seguidos em " + sku);
    }
}
