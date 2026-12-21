package designpatterns.architecture.servicelayer.before;

import designpatterns.architecture.servicelayer.Actor;
import designpatterns.architecture.servicelayer.Shop;
import designpatterns.architecture.servicelayer.Shop.OrderRow;
import designpatterns.architecture.servicelayer.Status;

/** POST /pedidos/{id}/cancelar, chamado pelo app. A versão mais cuidadosa das três, e mesmo assim esquece o estorno. */
public final class AppCancelController {

    private final Shop shop;

    public AppCancelController(Shop shop) {
        this.shop = shop;
    }

    public String handle(String orderId, Actor actor) {
        OrderRow o = shop.order(orderId);
        if (o == null) {
            return "404 pedido não encontrado";
        }
        if (!o.customer.equals(actor.name())) {
            return "403 o pedido não é seu";
        }
        if (o.status == Status.ENVIADO) {
            return "409 já foi enviado: abra uma devolução";
        }
        shop.begin();
        shop.updateStatus(orderId, Status.CANCELADO);
        shop.releaseReservation(orderId);
        shop.audit(orderId + " cancelado por " + actor.name());
        shop.commit();
        // falta o estorno: quem escreveu achou que o financeiro estornava sozinho
        shop.email(o.customer, "Pedido " + orderId + " cancelado");
        return "200 cancelado";
    }
}
