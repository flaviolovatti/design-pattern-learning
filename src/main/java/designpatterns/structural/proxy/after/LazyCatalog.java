package designpatterns.structural.proxy.after;

import designpatterns.structural.proxy.Catalog;

import java.util.function.Supplier;

/**
 * DEPOIS (1): proxy virtual. Se passa pelo catálogo, mas só cria o real na primeira chamada.
 * O cliente não sabe a diferença: recebe um {@link Catalog} como qualquer outro.
 */
public final class LazyCatalog implements Catalog {

    private final Supplier<Catalog> factory;
    private volatile Catalog real;

    public LazyCatalog(Supplier<Catalog> factory) {
        this.factory = factory;
    }

    private Catalog real() {
        Catalog r = real;
        if (r == null) {
            synchronized (this) {
                r = real;
                if (r == null) real = r = factory.get();
            }
        }
        return r;
    }

    public boolean isConnected() {
        return real != null;
    }

    @Override public Product find(String sku) { return real().find(sku); }
    @Override public void updatePrice(String sku, long cents) { real().updatePrice(sku, cents); }
}
