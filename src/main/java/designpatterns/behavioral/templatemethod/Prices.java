package designpatterns.behavioral.templatemethod;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Conversão de preço decimal para centavos, sem passar por double. */
public final class Prices {

    private Prices() {
    }

    /** "29,90" ou "59.90" → 2990. Aceita sinal, para que o preço negativo chegue até a validação. */
    public static long decimalToCents(String s) {
        return new BigDecimal(s.trim().replace(',', '.'))
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}
