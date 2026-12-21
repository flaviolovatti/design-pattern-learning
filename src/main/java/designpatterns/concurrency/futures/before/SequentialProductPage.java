package designpatterns.concurrency.futures.before;

import designpatterns.concurrency.futures.Catalog;
import designpatterns.concurrency.futures.Catalog.Freight;
import designpatterns.concurrency.futures.Catalog.Price;
import designpatterns.concurrency.futures.Catalog.Reviews;
import designpatterns.concurrency.futures.ProductView;

/** Antes, versão 1: uma chamada depois da outra. O tempo da página é a soma das quatro. */
public final class SequentialProductPage {

    private final Catalog catalog;

    public SequentialProductPage(Catalog catalog) {
        this.catalog = catalog;
    }

    public ProductView show(String sku) {
        Price price = catalog.price(sku);        // 120 ms
        int stock = catalog.stock(sku);          // + 80 ms
        Reviews reviews = catalog.reviews(sku);  // + 150 ms
        Freight freight = catalog.freight(sku);  // + 200 ms: nenhuma depende da outra, e mesmo assim esperam em fila
        return new ProductView(price, stock, freight, reviews);
    }
}
