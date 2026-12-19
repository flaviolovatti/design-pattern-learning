package designpatterns.structural.adapter.after;

import designpatterns.structural.adapter.PaymentGateway;
import designpatterns.structural.adapter.PaymentGateway.Result;

/** O cliente: só conhece o alvo. Nenhum código de terceiro, nenhuma conversão de unidade. */
public class CheckoutService {

    private final PaymentGateway gateway;

    public CheckoutService(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public String pay(String orderId, long cents, String card) {
        return switch (gateway.charge(cents, card, orderId)) {
            case Result.Approved a -> "PAGO (" + a.transactionId() + ")";
            case Result.Declined d -> "RECUSADO: " + d.reason();
            case Result.Unavailable u -> "TENTE MAIS TARDE: " + u.detail();
        };
    }
}
