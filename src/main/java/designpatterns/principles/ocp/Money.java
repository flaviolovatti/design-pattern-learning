package designpatterns.principles.ocp;

/** Formata centavos como reais inteiros com separador de milhar: 100000 → "1.000". */
public final class Money {

    private Money() {
    }

    public static String reais(long cents) {
        return String.format(java.util.Locale.forLanguageTag("pt-BR"), "%,d", cents / 100);
    }
}
