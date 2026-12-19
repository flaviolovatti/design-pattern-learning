package designpatterns.structural.adapter.after;

import designpatterns.structural.adapter.PaymentGateway;
import designpatterns.structural.adapter.ThirdParty;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

/**
 * DEPOIS: um adaptador de objeto. Implementa a nossa interface e guarda o SDK (composição).
 * Toda a tradução mora aqui, num lugar só e testável:
 * <ul>
 *   <li>unidade: centavos → reais sem passar por aritmética de double imprecisa;</li>
 *   <li>vocabulário: "00", "51", "05" → {@link Result} tipado;</li>
 *   <li>falha: {@code IOException} → {@link Result.Unavailable}, que o domínio sabe tratar.</li>
 * </ul>
 */
public final class PagFacilAdapter implements PaymentGateway {

    private static final Map<String, String> REASONS = Map.of(
            "51", "saldo insuficiente", "05", "não autorizada pelo emissor", "54", "cartão vencido");

    private final ThirdParty.PagFacilSdk sdk;

    public PagFacilAdapter(ThirdParty.PagFacilSdk sdk) {
        this.sdk = sdk;
    }

    @Override public String name() { return "PagFácil"; }

    @Override
    public Result charge(long cents, String cardToken, String idempotencyKey) {
        // O SDK faz (long) (reais * 100), e 0.29 * 100 = 28.999999999999996 em double.
        // O adaptador conhece esse defeito do adaptado e compensa com 0,01 centavo antes de entregar.
        // É o tipo de detalhe que precisa morar num lugar só, com teste.
        double reais = BigDecimal.valueOf(cents, 2).doubleValue() + 0.000_1;
        try {
            String[] resp = sdk.autorizar(cardToken, reais, idempotencyKey).split("\\|");
            return switch (resp[0]) {
                case "00" -> new Result.Approved(resp[1]);
                default -> new Result.Declined(REASONS.getOrDefault(resp[0], "recusada (código " + resp[0] + ")"));
            };
        } catch (IOException e) {
            return new Result.Unavailable("PagFácil: " + e.getMessage());
        }
    }
}
