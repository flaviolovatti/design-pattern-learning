package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketOrder;

import java.util.List;

/** Papel: entregar pedidos novos e receber a confirmação de envio ou o cancelamento. */
public interface OrderSource {

    List<MarketOrder> pullOrders();

    void confirmShipment(String orderId, String tracking);

    void cancelOrder(String orderId);
}
