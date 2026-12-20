package designpatterns.behavioral.visitor.after;

import designpatterns.behavioral.visitor.after.Items.Digital;
import designpatterns.behavioral.visitor.after.Items.GiftCard;
import designpatterns.behavioral.visitor.after.Items.Item;
import designpatterns.behavioral.visitor.after.Items.Physical;
import designpatterns.behavioral.visitor.after.Items.Service;
import designpatterns.behavioral.visitor.after.Items.Subscription;

import java.util.ArrayList;
import java.util.List;

/**
 * Visitante com estado: acumula o que vai na caixa enquanto visita os itens.
 * Não devolve nada por item (Void), e o resultado sai de box() no final.
 */
public final class PackingVisitor implements ItemVisitor<Void> {

    public record Box(List<String> items, int weightGrams) {
        public boolean needsDelivery() {
            return !items.isEmpty();
        }
    }

    private final List<String> inBox = new ArrayList<>();
    private int weight;

    @Override
    public Void visitPhysical(Physical item) {
        inBox.add(item.name());
        weight += item.weightGrams();
        return null;
    }

    @Override
    public Void visitDigital(Digital item) {
        return null;   // vai por e-mail
    }

    @Override
    public Void visitService(Service item) {
        return null;   // o técnico vai até o cliente
    }

    @Override
    public Void visitGiftCard(GiftCard item) {
        return null;   // código enviado por e-mail
    }

    @Override
    public Void visitSubscription(Subscription item) {
        inBox.add(item.name() + " (1ª caixa)");
        weight += item.boxWeightGrams();
        return null;
    }

    public Box box() {
        return new Box(List.copyOf(inBox), weight);
    }

    public static Box pack(List<Item> items) {
        PackingVisitor packing = new PackingVisitor();
        items.forEach(i -> i.accept(packing));
        return packing.box();
    }
}
