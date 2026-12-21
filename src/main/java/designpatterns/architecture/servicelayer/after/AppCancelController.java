package designpatterns.architecture.servicelayer.after;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.servicelayer.Actor;
import designpatterns.architecture.servicelayer.Shop;

/** POST /pedidos/{id}/cancelar: traduz HTTP para a chamada do serviço e a resposta (ou a exceção) para status HTTP. */
public final class AppCancelController {

    private final OrderService service;

    public AppCancelController(OrderService service) {
        this.service = service;
    }

    public String handle(String orderId, Actor actor) {
        try {
            var r = service.cancel(orderId, "pedido pelo app", actor);
            return "200 cancelado" + (r.refundedCents() > 0 ? ", estorno de " + brl(r.refundedCents()) : "");
        } catch (OrderService.NotFound e) {
            return "404 " + e.getMessage();
        } catch (OrderService.NotAllowed e) {
            return "403 " + e.getMessage();
        } catch (IllegalStateException e) {
            return "409 " + e.getMessage();
        } catch (Shop.GatewayDown e) {
            return "503 tente de novo em instantes";
        }
    }
}
