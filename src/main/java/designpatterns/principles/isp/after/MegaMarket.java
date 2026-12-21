package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.MarketplaceApi;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/** O marketplace grande: implementa os 7 papéis, com o mesmo código de antes. */
public final class MegaMarket implements CatalogPublisher, StockSync, OrderSource, ReturnsHandler,
        QuestionInbox, AdsManager, PayoutSource {

    private final MarketplaceApi api;

    public MegaMarket(MarketplaceApi api) {
        this.api = api;
    }

    @Override public void publishCatalog(List<String> skus) { api.call("PUT /items (" + skus.size() + ")"); }
    @Override public void updatePrice(String sku, long cents) { api.call("PUT /items/" + sku + "/price"); }
    @Override public void syncStock(String sku, int qty) { api.call("PUT /items/" + sku + "/stock"); }
    @Override public List<MarketOrder> pullOrders() { return api.listOrders(); }
    @Override public void confirmShipment(String orderId, String tracking) { api.call("POST /orders/" + orderId + "/shipment"); }
    @Override public void cancelOrder(String orderId) { api.call("POST /orders/" + orderId + "/cancel"); }
    @Override public List<ReturnRequest> pendingReturns() { return api.listClaims(); }
    @Override public void processReturn(ReturnRequest r) { api.refund(r); }
    @Override public List<String> pendingQuestions() { api.call("GET /questions"); return List.of(); }
    @Override public void answerQuestion(String questionId, String text) { api.call("POST /questions/" + questionId); }
    @Override public void createCampaign(String name, long budgetCents) { api.call("POST /ads/campaigns"); }
    @Override public String campaignReport(String name) { api.call("GET /ads/campaigns/" + name); return "ok"; }
    @Override public long payoutCents(String month) { api.call("GET /payouts/" + month); return 1_874_300; }
}
