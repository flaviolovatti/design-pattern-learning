package designpatterns.principles.ocp.before;

/** O rótulo do relatório do marketing: o terceiro switch sobre o tipo. Este a Black Friday lembrou de mudar. */
public final class CampaignReport {

    private CampaignReport() {
    }

    public static String label(Campaign c) {
        return switch (c.type) {
            case "PERCENT" -> "percentual";
            case "BUY3PAY2" -> "leve 3 pague 2";
            case "FIXED" -> "valor fixo";
            case "FREE_SHIPPING" -> "frete";
            case "PROGRESSIVE" -> "progressivo";
            default -> "outros";
        };
    }
}
