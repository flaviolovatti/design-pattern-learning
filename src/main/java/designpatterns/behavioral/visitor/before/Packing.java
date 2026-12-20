package designpatterns.behavioral.visitor.before;

import designpatterns.behavioral.visitor.before.Items.Item;
import designpatterns.behavioral.visitor.before.Items.Physical;

import java.util.ArrayList;
import java.util.List;

/** Separa o que vai na caixa e soma o peso para a transportadora. */
public final class Packing {

    public record Box(List<String> items, int weightGrams) {
        public boolean needsDelivery() {
            return !items.isEmpty();
        }
    }

    public Box pack(List<Item> items) {
        List<String> inBox = new ArrayList<>();
        int weight = 0;
        for (Item item : items) {
            if (item instanceof Physical p) {
                inBox.add(p.name());
                weight += p.weightGrams();
            }
            // digital, serviço e vale-presente não vão na caixa... e a assinatura também não, sem ninguém decidir isso
        }
        return new Box(inBox, weight);
    }
}
