package designpatterns.behavioral.visitor.after;

import designpatterns.behavioral.visitor.after.Items.Digital;
import designpatterns.behavioral.visitor.after.Items.GiftCard;
import designpatterns.behavioral.visitor.after.Items.Item;
import designpatterns.behavioral.visitor.after.Items.Physical;
import designpatterns.behavioral.visitor.after.Items.Service;
import designpatterns.behavioral.visitor.after.Items.Subscription;

import java.util.List;

/**
 * Operação nova, o lado barato do Visitor: programa de pontos sem tocar em nenhuma classe de item.
 * 1 ponto por real, 2 em digital (margem maior), nenhum no vale-presente (seria ponto em dobro quando ele for usado).
 */
public final class LoyaltyPoints implements ItemVisitor<Long> {

    @Override
    public Long visitPhysical(Physical item) {
        return item.priceCents() / 100;
    }

    @Override
    public Long visitDigital(Digital item) {
        return item.priceCents() / 100 * 2;
    }

    @Override
    public Long visitService(Service item) {
        return item.priceCents() / 100;
    }

    @Override
    public Long visitGiftCard(GiftCard item) {
        return 0L;
    }

    @Override
    public Long visitSubscription(Subscription item) {
        return item.priceCents() / 100;
    }

    public static long total(List<Item> items) {
        LoyaltyPoints points = new LoyaltyPoints();
        return items.stream().mapToLong(i -> i.accept(points)).sum();
    }
}
