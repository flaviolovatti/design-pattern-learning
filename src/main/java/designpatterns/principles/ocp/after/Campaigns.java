package designpatterns.principles.ocp.after;

import java.util.List;

/**
 * O registro das campanhas ativas, o único lugar que muda quando uma campanha entra.
 * Dentro do estágio ORDER a ordem conta: a progressiva vem antes do valor fixo.
 */
public final class Campaigns {

    private Campaigns() {
    }

    public static List<DiscountRule> regular() {
        return List.of(new CategoryPercent("ELETRONICOS", 10), new BuyThreePayTwo("MODA"),
                new FixedOffAbove(40_000, 3_000), new FreeShippingAbove(29_900));
    }

    public static List<DiscountRule> blackFriday() {
        return List.of(new CategoryPercent("ELETRONICOS", 10), new BuyThreePayTwo("MODA"),
                ProgressiveTiers.blackFriday(),   // a única linha nova
                new FixedOffAbove(40_000, 3_000), new FreeShippingAbove(29_900));
    }
}
