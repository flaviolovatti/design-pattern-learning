package designpatterns.architecture.aggregate.before;

import java.util.ArrayList;
import java.util.List;

/** Produto do catálogo, com estoque e avaliações. O pedido anêmico guarda uma referência para ele inteiro. */
public class ProductEntity {
    public String sku;
    public String name;
    public long priceCents;
    public int stock;
    public List<String> reviews = new ArrayList<>();
}
