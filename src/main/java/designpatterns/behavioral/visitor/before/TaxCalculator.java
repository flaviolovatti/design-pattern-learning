package designpatterns.behavioral.visitor.before;

import designpatterns.behavioral.visitor.before.Items.Digital;
import designpatterns.behavioral.visitor.before.Items.Item;
import designpatterns.behavioral.visitor.before.Items.Physical;
import designpatterns.behavioral.visitor.before.Items.Service;

import java.util.List;

/** Imposto estimado por item: ICMS 18% em mercadoria, ISS 5% em digital e serviço. */
public final class TaxCalculator {

    public long taxOf(Item item) {
        if (item instanceof Physical) {
            return item.priceCents() * 18 / 100;
        } else if (item instanceof Digital || item instanceof Service) {
            return item.priceCents() * 5 / 100;
        } else {
            return 0;   // vale-presente não é tributado na venda... e qualquer tipo novo também não
        }
    }

    public long total(List<Item> items) {
        return items.stream().mapToLong(this::taxOf).sum();
    }
}
