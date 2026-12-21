package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketplaceApi;

import java.util.List;

/** A vitrine social: um papel, dois métodos. */
public final class Vitrine implements CatalogPublisher {

    private final MarketplaceApi api;

    public Vitrine(MarketplaceApi api) {
        this.api = api;
    }

    @Override public void publishCatalog(List<String> skus) { api.call("POST /feed (" + skus.size() + ")"); }
    @Override public void updatePrice(String sku, long cents) { api.call("POST /feed/" + sku); }
}
