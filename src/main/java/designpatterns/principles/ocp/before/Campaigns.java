package designpatterns.principles.ocp.before;

import java.util.List;

/** As campanhas ativas: as quatro de sempre e a lista da Black Friday. */
public final class Campaigns {

    private Campaigns() {
    }

    public static List<Campaign> regular() {
        return List.of(Campaign.percent("ELETRONICOS", 10), Campaign.buy3pay2("MODA"),
                Campaign.fixed(40_000, 3_000), Campaign.freeShipping(29_900));
    }

    public static List<Campaign> blackFriday() {
        return List.of(Campaign.percent("ELETRONICOS", 10), Campaign.buy3pay2("MODA"), Campaign.progressive(),
                Campaign.fixed(40_000, 3_000), Campaign.freeShipping(29_900));
    }
}
