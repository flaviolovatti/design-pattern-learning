package designpatterns.concurrency.futures.before;

import designpatterns.concurrency.futures.Catalog;
import designpatterns.concurrency.futures.Catalog.Freight;
import designpatterns.concurrency.futures.Catalog.Price;
import designpatterns.concurrency.futures.Catalog.Reviews;
import designpatterns.concurrency.futures.ProductView;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Antes, versão 2: as quatro chamadas em paralelo num pool, e get() na ordem em que a página é montada.
 * Mais rápido, mas get() sem prazo espera para sempre, e um erro deixa as outras chamadas rodando sozinhas.
 */
public final class FutureProductPage {

    private final Catalog catalog;
    private final ExecutorService pool;

    public FutureProductPage(Catalog catalog, ExecutorService pool) {
        this.catalog = catalog;
        this.pool = pool;
    }

    public ProductView show(String sku) throws InterruptedException, ExecutionException {
        Future<Price> price = pool.submit(() -> catalog.price(sku));
        Future<Integer> stock = pool.submit(() -> catalog.stock(sku));
        Future<Reviews> reviews = pool.submit(() -> catalog.reviews(sku));
        Future<Freight> freight = pool.submit(() -> catalog.freight(sku));

        Price p = price.get();      // sem prazo: se o serviço travar, a página trava junto
        int s = stock.get();
        Reviews r = reviews.get();  // avaliações fora do ar? ExecutionException, e a página inteira vira 500
        Freight f = freight.get();  // ...enquanto esta chamada continua rodando, sem ninguém para ler o resultado
        return new ProductView(p, s, f, r);
    }
}
