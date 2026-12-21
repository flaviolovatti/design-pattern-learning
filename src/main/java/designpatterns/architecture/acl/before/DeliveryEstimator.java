package designpatterns.architecture.acl.before;

import designpatterns.architecture.acl.LegacyErp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Previsão de entrega: emissão + 7 dias. Quem escreveu leu a data do ERP como yyMMdd,
 * o formato do outro sistema em que trabalhava. Nenhum erro: "211126" vira 26/11/2021.
 */
public final class DeliveryEstimator {

    private static final DateTimeFormatter WRONG = DateTimeFormatter.ofPattern("yyMMdd");

    private final LegacyErp erp;

    public DeliveryEstimator(LegacyErp erp) {
        this.erp = erp;
    }

    public LocalDate issuedOn(String numped) {
        return LocalDate.parse(LegacyOrder.from(erp.consulta(numped)).dtemis, WRONG);
    }

    public LocalDate estimate(String numped) {
        return issuedOn(numped).plusDays(7);
    }
}
