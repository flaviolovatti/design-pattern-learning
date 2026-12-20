package designpatterns.behavioral.visitor.modern;

/**
 * Os tipos de item como interface selada e records. Sem accept, sem interface de visitante:
 * o compilador conhece a lista fechada de tipos e confere cada switch.
 */
public sealed interface Item {

    String name();

    long priceCents();

    record Physical(String name, long priceCents, int weightGrams) implements Item { }

    record Digital(String name, long priceCents) implements Item { }

    record Service(String name, long priceCents, int hours) implements Item { }

    record GiftCard(long priceCents) implements Item {
        @Override
        public String name() {
            return "Vale-presente";
        }
    }

    record Subscription(String name, long priceCents, int months, int boxWeightGrams) implements Item { }
}
