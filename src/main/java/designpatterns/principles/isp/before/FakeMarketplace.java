package designpatterns.principles.isp.before;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.ReturnRequest;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * O fake do teste do OrderImportJob. O job usa pullOrders e confirmShipment,
 * mas a interface obriga a escrever os 13 métodos: 11 deles só existem para compilar.
 */
public final class FakeMarketplace implements MarketplaceIntegration {

    private final List<MarketOrder> orders;
    private final Set<String> used = new LinkedHashSet<>();
    private final List<String> confirmed = new ArrayList<>();

    public FakeMarketplace(List<MarketOrder> orders) {
        this.orders = orders;
    }

    public Set<String> used() { return used; }
    public List<String> confirmed() { return confirmed; }

    @Override public List<MarketOrder> pullOrders() { used.add("pullOrders"); return orders; }
    @Override public void confirmShipment(String orderId, String tracking) { used.add("confirmShipment"); confirmed.add(orderId); }

    @Override public void publishCatalog(List<String> skus) { throw notUsed("publishCatalog"); }
    @Override public void updatePrice(String sku, long cents) { throw notUsed("updatePrice"); }
    @Override public void syncStock(String sku, int qty) { throw notUsed("syncStock"); }
    @Override public void cancelOrder(String orderId) { throw notUsed("cancelOrder"); }
    @Override public List<ReturnRequest> pendingReturns() { throw notUsed("pendingReturns"); }
    @Override public void processReturn(ReturnRequest r) { throw notUsed("processReturn"); }
    @Override public List<String> pendingQuestions() { throw notUsed("pendingQuestions"); }
    @Override public void answerQuestion(String questionId, String text) { throw notUsed("answerQuestion"); }
    @Override public void createCampaign(String name, long budgetCents) { throw notUsed("createCampaign"); }
    @Override public String campaignReport(String name) { throw notUsed("campaignReport"); }
    @Override public long payoutCents(String month) { throw notUsed("payoutCents"); }

    private static AssertionError notUsed(String m) {
        return new AssertionError("o teste do OrderImportJob não usa " + m);
    }
}
