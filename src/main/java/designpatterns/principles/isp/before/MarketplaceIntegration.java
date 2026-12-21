package designpatterns.principles.isp.before;

import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/**
 * A interface "do marketplace": tudo o que a MegaMarket sabe fazer, virado contrato para todo canal.
 * 13 métodos, e todo canal novo precisa implementar os 13.
 */
public interface MarketplaceIntegration {

    void publishCatalog(List<String> skus);

    void updatePrice(String sku, long cents);

    void syncStock(String sku, int qty);

    List<MarketOrder> pullOrders();

    void confirmShipment(String orderId, String tracking);

    void cancelOrder(String orderId);

    List<ReturnRequest> pendingReturns();

    void processReturn(ReturnRequest r);

    List<String> pendingQuestions();

    void answerQuestion(String questionId, String text);

    void createCampaign(String name, long budgetCents);

    String campaignReport(String name);

    long payoutCents(String month);
}
