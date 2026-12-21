package designpatterns.architecture.servicelayer.after;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.servicelayer.Actor;

/** Ferramenta do atendimento: {@code cancelar P-2004 "motivo"}. Só traduz o resultado para uma mensagem. */
public final class SupportCli {

    private final OrderService service;

    public SupportCli(OrderService service) {
        this.service = service;
    }

    public String cancel(String orderId, String reason, Actor actor) {
        try {
            var r = service.cancel(orderId, reason, actor);
            return "ok: " + orderId + " cancelado, estorno " + brl(r.refundedCents()) + ", " + r.releasedUnits() + " unidade(s) liberada(s)";
        } catch (RuntimeException e) {
            return "não cancelado: " + e.getMessage();
        }
    }
}
