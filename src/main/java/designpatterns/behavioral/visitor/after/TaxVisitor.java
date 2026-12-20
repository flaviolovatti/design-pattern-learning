package designpatterns.behavioral.visitor.after;

import designpatterns.behavioral.visitor.after.Items.Digital;
import designpatterns.behavioral.visitor.after.Items.GiftCard;
import designpatterns.behavioral.visitor.after.Items.Item;
import designpatterns.behavioral.visitor.after.Items.Physical;
import designpatterns.behavioral.visitor.after.Items.Service;
import designpatterns.behavioral.visitor.after.Items.Subscription;

import java.util.List;

/** Imposto estimado: ICMS 18% em mercadoria, ISS 5% em digital e serviço, nada no vale-presente. */
public final class TaxVisitor implements ItemVisitor<Long> {

    @Override
    public Long visitPhysical(Physical item) {
        return item.priceCents() * 18 / 100;
    }

    @Override
    public Long visitDigital(Digital item) {
        return item.priceCents() * 5 / 100;
    }

    @Override
    public Long visitService(Service item) {
        return item.priceCents() * 5 / 100;
    }

    @Override
    public Long visitGiftCard(GiftCard item) {
        return 0L;
    }

    @Override
    public Long visitSubscription(Subscription item) {
        return item.priceCents() * 18 / 100;   // a caixa mensal é mercadoria: ICMS
    }

    public static long total(List<Item> items) {
        TaxVisitor tax = new TaxVisitor();
        return items.stream().mapToLong(i -> i.accept(tax)).sum();
    }
}
