package designpatterns.architecture.servicelayer.after;

import designpatterns.architecture.servicelayer.Actor;

/**
 * Um quarto ponto de entrada, chegado depois: o marketplace avisa que o comprador desistiu.
 * Herda permissão, transação, estorno, estoque, auditoria e e-mail sem copiar nada.
 */
public final class MarketplaceWebhook {

    private final OrderService service;

    public MarketplaceWebhook(OrderService service) {
        this.service = service;
    }

    public String onBuyerCancelled(String orderId) {
        try {
            service.cancel(orderId, "comprador desistiu no marketplace", new Actor("marketplace", Actor.Role.SISTEMA));
            return "204";
        } catch (RuntimeException e) {
            return "422 " + e.getMessage();
        }
    }
}
