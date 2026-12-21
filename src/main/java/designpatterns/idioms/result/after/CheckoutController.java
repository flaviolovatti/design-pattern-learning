package designpatterns.idioms.result.after;

import static designpatterns.common.Console.brl;

import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.InfraException;
import designpatterns.idioms.result.Response;

/**
 * O controller traduz cada erro de negócio numa resposta própria. Só InfraException vira 5xx.
 * O switch sobre o enum precisa de default: se alguém criar um Kind novo, o compilador não avisa.
 */
public final class CheckoutController {

    private final CheckoutService service;

    public CheckoutController(CheckoutService service) {
        this.service = service;
    }

    public Response submit(CheckoutRequest r) {
        try {
            return service.checkout(r).fold(CheckoutController::toResponse,
                    o -> new Response(201, "pedido " + o.id() + " confirmado: " + brl(o.totalCents())));
        } catch (InfraException e) {
            return new Response(503, "Estamos com instabilidade. Nada foi cobrado; tente em alguns minutos.");
        }
    }

    static Response toResponse(CheckoutError e) {
        switch (e.kind()) {
            case INVALID_INPUT:
                return new Response(422, "Corrija: " + String.join("; ", e.details()));
            case OUT_OF_STOCK:
                return new Response(409, e.details().get(0));
            case DECLINED:
                return new Response(402, "Cartão recusado (" + e.details().get(0) + "). Use outro cartão.");
            default:
                throw new IllegalStateException("erro sem tradução: " + e.kind());
        }
    }
}
