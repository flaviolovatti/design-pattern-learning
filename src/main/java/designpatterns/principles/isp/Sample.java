package designpatterns.principles.isp;

/**
 * Os dados da demo: a MegaMarket com 9 reclamações de devolução abertas e 3 pedidos novos,
 * a FeiraLocal com 5 reclamações e 2 pedidos, a Vitrine (só catálogo) sem nada.
 */
public final class Sample {

    private Sample() {
    }

    public static final String MEGA = "MegaMarket";
    public static final String FEIRA = "FeiraLocal";
    public static final String VITRINE = "Vitrine";

    public static MarketplaceApi mega() {
        MarketplaceApi api = new MarketplaceApi(MEGA);
        for (int i = 1; i <= 9; i++) {
            api.addClaim(new ReturnRequest("DM-" + (100 + i), MEGA, "M-" + (5000 + i), 4_990 + (i * 2_731L) % 15_000));
        }
        for (int i = 1; i <= 3; i++) {
            api.addOrder(new MarketOrder("M-" + (6000 + i), MEGA, 12_900L * i));
        }
        return api;
    }

    public static MarketplaceApi feira() {
        MarketplaceApi api = new MarketplaceApi(FEIRA);
        for (int i = 1; i <= 5; i++) {
            api.addClaim(new ReturnRequest("DF-" + (200 + i), FEIRA, "F-" + (700 + i), 3_990 + i * 1_250L));
        }
        for (int i = 1; i <= 2; i++) {
            api.addOrder(new MarketOrder("F-" + (800 + i), FEIRA, 8_900L * i));
        }
        return api;
    }

    public static MarketplaceApi vitrine() {
        return new MarketplaceApi(VITRINE);
    }

    /** Um argumento qualquer para a sonda chamar métodos que recebem uma devolução. */
    public static ReturnRequest probeClaim() {
        return new ReturnRequest("D-0", "sonda", "P-0", 100);
    }
}
