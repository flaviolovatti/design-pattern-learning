package designpatterns.principles.ocp.before;

import static designpatterns.principles.ocp.Money.reais;

/** O texto do banner da home: outro switch sobre o mesmo tipo, em outro arquivo. Ninguém lembrou dele. */
public final class BannerText {

    private BannerText() {
    }

    public static String of(Campaign c) {
        return switch (c.type) {
            case "PERCENT" -> c.pct + "% off em " + c.category;
            case "BUY3PAY2" -> "Leve 3, pague 2 em " + c.category;
            case "FIXED" -> "R$ " + reais(c.offCents) + " off acima de R$ " + reais(c.minCents);
            case "FREE_SHIPPING" -> "Frete grátis acima de R$ " + reais(c.minCents);
            default -> throw new IllegalArgumentException("tipo de campanha desconhecido: " + c.type);
        };
    }
}
