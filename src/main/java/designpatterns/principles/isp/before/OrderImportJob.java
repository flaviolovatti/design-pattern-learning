package designpatterns.principles.isp.before;

import designpatterns.principles.isp.MarketOrder;

/** Importa os pedidos novos e confirma o envio. Usa 2 dos 13 métodos da interface. */
public final class OrderImportJob {

    public int run(MarketplaceIntegration channel) {
        int n = 0;
        for (MarketOrder o : channel.pullOrders()) {
            channel.confirmShipment(o.id(), "BR" + o.id().hashCode());
            n++;
        }
        return n;
    }
}
