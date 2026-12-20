package designpatterns.architecture.ports.after.adapters;

import designpatterns.architecture.ports.PixNowApi;
import designpatterns.architecture.ports.after.core.PaymentGateway;

/** O segundo adaptador da mesma porta. Trocar de gateway é escrever este arquivo e mudar uma linha no Wiring. */
public final class PixNowPaymentAdapter implements PaymentGateway {

    private final PixNowApi api;

    public PixNowPaymentAdapter(PixNowApi api) {
        this.api = api;
    }

    @Override
    public Charge charge(String paymentToken, long amountCents) {
        PixNowApi.Response r = api.cobrar(paymentToken, amountCents);   // os dois falam centavos
        return switch (r.status()) {
            case 201 -> new Charge(Status.APPROVED, r.txid());
            case 402 -> new Charge(Status.DECLINED, null);
            default -> new Charge(Status.UNAVAILABLE, null);
        };
    }
}
