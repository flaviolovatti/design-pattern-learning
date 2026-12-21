package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.MarketplaceApi;

import java.util.List;

/**
 * O marketplace pequeno: 3 papéis, 6 métodos, nenhum stub. Não é ReturnsHandler porque não estorna por API,
 * e o compilador impede que ele entre no job de devoluções.
 */
public final class FeiraLocal implements CatalogPublisher, StockSync, OrderSource {

    private final MarketplaceApi api;

    public FeiraLocal(MarketplaceApi api) {
        this.api = api;
    }

    @Override public void publishCatalog(List<String> skus) { api.call("POST /produtos (" + skus.size() + ")"); }
    @Override public void updatePrice(String sku, long cents) { api.call("PATCH /produtos/" + sku); }
    @Override public void syncStock(String sku, int qty) { api.call("PATCH /produtos/" + sku + "/estoque"); }
    @Override public List<MarketOrder> pullOrders() { return api.listOrders(); }
    @Override public void confirmShipment(String orderId, String tracking) { api.call("POST /pedidos/" + orderId + "/envio"); }
    @Override public void cancelOrder(String orderId) { api.call("POST /pedidos/" + orderId + "/cancelar"); }
}
