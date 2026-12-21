package designpatterns.concurrency.futures.after;

import static java.util.concurrent.CompletableFuture.supplyAsync;

import designpatterns.concurrency.futures.Catalog;
import designpatterns.concurrency.futures.Catalog.Freight;
import designpatterns.concurrency.futures.Catalog.Price;
import designpatterns.concurrency.futures.Catalog.Reviews;
import designpatterns.concurrency.futures.ProductView;
import designpatterns.concurrency.futures.SimClock;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Depois: a página como composição de CompletableFutures, com executor explícito.
 * Preço e estoque são obrigatórios; frete e avaliações têm prazo e valor de reserva, e degradam em vez de derrubar.
 */
public final class AsyncProductPage {

    /** Prazo das partes opcionais, contado do início da página. */
    public static final long OPTIONAL_TIMEOUT_MS = 300;

    private final Catalog catalog;
    private final Executor pool;
    private final SimClock clock;

    public AsyncProductPage(Catalog catalog, Executor pool, SimClock clock) {
        this.catalog = catalog;
        this.pool = pool;
        this.clock = clock;
    }

    /** Primeira tentativa: allOf. Junta tudo, mas só falha depois que TODAS as partes terminarem. */
    public CompletableFuture<ProductView> showWaitingForAll(String sku) {
        CompletableFuture<Price> price = supplyAsync(() -> catalog.price(sku), pool);
        CompletableFuture<Integer> stock = supplyAsync(() -> catalog.stock(sku), pool);
        CompletableFuture<Reviews> reviews = optional(supplyAsync(() -> catalog.reviews(sku), pool));
        CompletableFuture<Freight> freight = optional(supplyAsync(() -> catalog.freight(sku), pool));
        return CompletableFuture.allOf(price, stock, reviews, freight)
                .thenApply(v -> new ProductView(price.join(), stock.join(), freight.join(), reviews.join()));
    }

    /** A versão que fica: falha assim que uma parte obrigatória falha, e degrada as opcionais. */
    public CompletableFuture<ProductView> show(String sku) {
        CompletableFuture<Price> price = supplyAsync(() -> catalog.price(sku), pool);
        CompletableFuture<Integer> stock = supplyAsync(() -> catalog.stock(sku), pool);
        CompletableFuture<Reviews> reviewsCall = supplyAsync(() -> catalog.reviews(sku), pool);
        CompletableFuture<Freight> freightCall = supplyAsync(() -> catalog.freight(sku), pool);
        CompletableFuture<Reviews> reviews = optional(reviewsCall);
        CompletableFuture<Freight> freight = optional(freightCall);

        CompletableFuture<ProductView> page = new CompletableFuture<>();
        CompletableFuture.allOf(price, stock, reviews, freight)
                .thenApply(v -> new ProductView(price.join(), stock.join(), freight.join(), reviews.join()))
                .thenAccept(page::complete);           // na falha, quem completa é o bloco abaixo
        for (CompletableFuture<?> mandatory : List.of(price, stock)) {
            mandatory.whenComplete((v, e) -> {
                if (e != null) {
                    page.completeExceptionally(e);      // falha rápido: não espera as outras
                }
            });
        }
        // Tentativa de não deixar trabalho para trás. Não adianta: cancel(true) num CompletableFuture
        // marca o futuro como cancelado, mas não interrompe a thread que está calculando.
        page.whenComplete((v, e) -> {
            if (e != null) {
                List.of(price, stock, reviewsCall, freightCall).forEach(f -> f.cancel(true));
            }
        });
        return page;
    }

    /** Opcional: prazo de 300 ms e, se não vier ou falhar, null ("a calcular", "indisponíveis"). */
    private <T> CompletableFuture<T> optional(CompletableFuture<T> call) {
        // em produção: call.completeOnTimeout(null, 300, MILLISECONDS); aqui o prazo corre no relógio simulado
        return clock.completeOnTimeout(call, null, OPTIONAL_TIMEOUT_MS)
                .exceptionally(e -> null);
    }
}
