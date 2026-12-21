package designpatterns.concurrency.futures.modern;

import static designpatterns.common.Console.brl;

import designpatterns.concurrency.futures.Catalog;
import designpatterns.concurrency.futures.Catalog.Freight;
import designpatterns.concurrency.futures.Catalog.Price;
import designpatterns.concurrency.futures.Catalog.Reviews;
import designpatterns.concurrency.futures.modern.PageScope.PageFailed;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Moderno: código bloqueante e sequencial na escrita, rodando em threads virtuais dentro de um escopo.
 * O resultado é um record; as partes opcionais são {@link Part}, e quem renderiza é obrigado a tratar as duas formas.
 */
public final class ProductPages {

    private ProductPages() {
    }

    public static final long OPTIONAL_TIMEOUT_MS = 300;

    public record ProductPage(Price price, int stock, Part<Freight> freight, Part<Reviews> reviews) {

        public boolean degraded() {
            return freight instanceof Part.Degraded || reviews instanceof Part.Degraded;
        }

        @Override
        public String toString() {
            String f = switch (freight) {
                case Part.Available<Freight>(var fr) -> "frete " + brl(fr.cents()) + " (" + fr.days() + " dias)";
                case Part.Degraded<Freight>(var why) -> "frete a calcular";
            };
            String r = switch (reviews) {
                case Part.Available<Reviews>(var rv) -> "★ " + rv.tenths() / 10 + "," + rv.tenths() % 10 + " (" + rv.count() + ")";
                case Part.Degraded<Reviews>(var why) -> "avaliações indisponíveis";
            };
            return brl(price.cents()) + " · " + stock + " em estoque · " + f + " · " + r;
        }
    }

    /**
     * Uma thread virtual por chamada, get() bloqueante, e nada escapa do bloco try.
     * @param executor em produção {@code Executors.newVirtualThreadPerTaskExecutor()}; o escopo fecha o executor
     */
    public static ProductPage show(Catalog catalog, String sku, Supplier<ExecutorService> executor, LongSupplier clock)
            throws PageFailed, InterruptedException {
        try (var scope = new PageScope(executor.get(), clock, OPTIONAL_TIMEOUT_MS)) {
            Future<Price> price = scope.forkRequired(() -> catalog.price(sku));
            Future<Integer> stock = scope.forkRequired(() -> catalog.stock(sku));
            Future<Reviews> reviews = scope.fork(() -> catalog.reviews(sku));
            Future<Freight> freight = scope.fork(() -> catalog.freight(sku));

            return new ProductPage(scope.required(price), scope.required(stock),
                    scope.optional(freight), scope.optional(reviews));
        }
    }
}
