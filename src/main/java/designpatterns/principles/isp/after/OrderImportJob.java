package designpatterns.principles.isp.after;

import designpatterns.principles.isp.MarketOrder;

/** Importa pedidos. Enxerga os 3 métodos de OrderSource, não os 13 do canal. */
public final class OrderImportJob {

    public int run(OrderSource channel) {
        int n = 0;
        for (MarketOrder o : channel.pullOrders()) {
            channel.confirmShipment(o.id(), "BR" + o.id().hashCode());
            n++;
        }
        return n;
    }
}
