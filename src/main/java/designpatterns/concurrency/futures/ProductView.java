package designpatterns.concurrency.futures;

import static designpatterns.common.Console.brl;

import designpatterns.concurrency.futures.Catalog.Freight;
import designpatterns.concurrency.futures.Catalog.Price;
import designpatterns.concurrency.futures.Catalog.Reviews;

/**
 * A página do produto montada, no estilo clássico: preço e estoque obrigatórios; frete e avaliações
 * podem vir nulos, e aí a página mostra "a calcular" e "indisponíveis".
 */
public final class ProductView {

    private final Price price;
    private final int stock;
    private final Freight freight;
    private final Reviews reviews;

    public ProductView(Price price, int stock, Freight freight, Reviews reviews) {
        this.price = price;
        this.stock = stock;
        this.freight = freight;
        this.reviews = reviews;
    }

    public boolean degraded() {
        return freight == null || reviews == null;
    }

    @Override
    public String toString() {
        String f = freight == null ? "frete a calcular" : "frete " + brl(freight.cents()) + " (" + freight.days() + " dias)";
        String r = reviews == null ? "avaliações indisponíveis"
                : "★ " + reviews.tenths() / 10 + "," + reviews.tenths() % 10 + " (" + reviews.count() + ")";
        return brl(price.cents()) + " · " + stock + " em estoque · " + f + " · " + r;
    }
}
