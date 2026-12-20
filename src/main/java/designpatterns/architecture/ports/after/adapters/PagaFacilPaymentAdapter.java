package designpatterns.architecture.ports.after.adapters;

import designpatterns.architecture.ports.PagaFacilSdk;
import designpatterns.architecture.ports.after.core.PaymentGateway;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Adaptador de saída (driven): implementa a porta do núcleo falando a língua do PagaFácil.
 * Centavos viram reais, o Map vira Charge e a exceção de rede vira UNAVAILABLE, tudo aqui.
 */
public final class PagaFacilPaymentAdapter implements PaymentGateway {

    private final PagaFacilSdk sdk;

    public PagaFacilPaymentAdapter(PagaFacilSdk sdk) {
        this.sdk = sdk;
    }

    @Override
    public Charge charge(String paymentToken, long amountCents) {
        try {
            Map<String, String> r = sdk.charge(paymentToken, BigDecimal.valueOf(amountCents, 2));
            Status status = "APPROVED".equals(r.get("status")) ? Status.APPROVED : Status.DECLINED;
            return new Charge(status, r.get("transaction_id"));
        } catch (IllegalStateException e) {
            return new Charge(Status.UNAVAILABLE, null);
        }
    }
}
