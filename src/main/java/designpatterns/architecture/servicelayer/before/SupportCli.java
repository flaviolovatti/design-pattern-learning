package designpatterns.architecture.servicelayer.before;

import designpatterns.architecture.servicelayer.Actor;
import designpatterns.architecture.servicelayer.Shop;
import designpatterns.architecture.servicelayer.Shop.OrderRow;
import designpatterns.architecture.servicelayer.Status;

/**
 * Ferramenta do atendimento: {@code cancelar P-2004}. Não checa permissão nem status,
 * avisa o cliente antes de fazer o resto e não usa transação.
 */
public final class SupportCli {

    private final Shop shop;

    public SupportCli(Shop shop) {
        this.shop = shop;
    }

    public String cancel(String orderId, Actor actor) {
        OrderRow o = shop.order(orderId);
        if (o == null) {
            return "pedido não encontrado";
        }
        // ninguém pergunta se actor pode cancelar, nem se o pedido já foi enviado
        shop.email(o.customer, "Pedido " + orderId + " cancelado pelo atendimento");
        try {
            if (shop.isCharged(orderId)) {
                shop.refund(orderId);
            }
        } catch (Shop.GatewayDown e) {
            return "erro: " + e.getMessage();   // o e-mail já foi
        }
        shop.updateStatus(orderId, Status.CANCELADO);
        shop.releaseReservation(orderId);
        shop.audit(orderId + " cancelado por " + actor.name());
        return "ok, cancelado";
    }
}
