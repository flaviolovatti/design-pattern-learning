package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketOrder;

import java.util.ArrayList;
import java.util.List;

/** O fake do teste do OrderImportJob: 3 métodos, todos com sentido no teste. */
public final class FakeOrderSource implements OrderSource {

    private final List<MarketOrder> orders;
    private final List<String> confirmed = new ArrayList<>();

    public FakeOrderSource(List<MarketOrder> orders) {
        this.orders = orders;
    }

    public List<String> confirmed() { return confirmed; }

    @Override public List<MarketOrder> pullOrders() { return orders; }
    @Override public void confirmShipment(String orderId, String tracking) { confirmed.add(orderId); }
    @Override public void cancelOrder(String orderId) { }
}
