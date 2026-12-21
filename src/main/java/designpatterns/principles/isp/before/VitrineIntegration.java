package designpatterns.principles.isp.before;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.MarketplaceApi;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/** Uma vitrine social: só mostra o catálogo e manda o cliente para o site. Dos 13 métodos, usa 2. */
public final class VitrineIntegration implements MarketplaceIntegration {

    private final MarketplaceApi api;

    public VitrineIntegration(MarketplaceApi api) {
        this.api = api;
    }

    @Override public void publishCatalog(List<String> skus) { api.call("POST /feed (" + skus.size() + ")"); }
    @Override public void updatePrice(String sku, long cents) { api.call("POST /feed/" + sku); }
    @Override public void syncStock(String sku, int qty) { }                              // a vitrine mostra "consulte"
    @Override public List<MarketOrder> pullOrders() { return List.of(); }                // os pedidos são no site
    @Override public void confirmShipment(String orderId, String tracking) { throw unsupported(); }
    @Override public void cancelOrder(String orderId) { throw unsupported(); }
    @Override public List<ReturnRequest> pendingReturns() { throw unsupported(); }
    @Override public void processReturn(ReturnRequest r) { throw unsupported(); }
    @Override public List<String> pendingQuestions() { throw unsupported(); }
    @Override public void answerQuestion(String questionId, String text) { throw unsupported(); }
    @Override public void createCampaign(String name, long budgetCents) { throw unsupported(); }
    @Override public String campaignReport(String name) { throw unsupported(); }
    @Override public long payoutCents(String month) { throw unsupported(); }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("a Vitrine só publica catálogo");
    }
}
