package designpatterns.principles.isp.before;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.MarketplaceApi;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/**
 * Um marketplace pequeno: tem catálogo, estoque, pedidos e lista as reclamações de devolução,
 * mas não estorna por API (o estorno é feito no painel dele). O resto virou stub para compilar.
 */
public final class FeiraLocalIntegration implements MarketplaceIntegration {

    private final MarketplaceApi api;

    public FeiraLocalIntegration(MarketplaceApi api) {
        this.api = api;
    }

    @Override public void publishCatalog(List<String> skus) { api.call("POST /produtos (" + skus.size() + ")"); }
    @Override public void updatePrice(String sku, long cents) { api.call("PATCH /produtos/" + sku); }
    @Override public void syncStock(String sku, int qty) { api.call("PATCH /produtos/" + sku + "/estoque"); }
    @Override public List<MarketOrder> pullOrders() { return api.listOrders(); }
    @Override public void confirmShipment(String orderId, String tracking) { api.call("POST /pedidos/" + orderId + "/envio"); }
    @Override public void cancelOrder(String orderId) { api.call("POST /pedidos/" + orderId + "/cancelar"); }
    @Override public List<ReturnRequest> pendingReturns() { return api.listClaims(); }

    @Override
    public void processReturn(ReturnRequest r) {
        // a FeiraLocal não tem API de estorno: o estorno é feito no painel dela. Deixei vazio.
    }

    @Override public List<String> pendingQuestions() { return List.of(); }               // não tem perguntas
    @Override public void answerQuestion(String questionId, String text) { }             // idem
    @Override public void createCampaign(String name, long budgetCents) { throw new UnsupportedOperationException("FeiraLocal não tem anúncios"); }
    @Override public String campaignReport(String name) { return null; }
    @Override public long payoutCents(String month) { return 0; }                         // o repasse vem por planilha
}
