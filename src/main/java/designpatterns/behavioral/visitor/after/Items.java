package designpatterns.behavioral.visitor.after;

/**
 * Os tipos de item com Visitor: cada um sabe só aceitar um visitante e chamar o visit certo.
 * É o "despacho duplo": o tipo do item escolhe o método, e o visitante escolhe a operação.
 */
public final class Items {

    private Items() {
    }

    public interface Item {
        String name();

        long priceCents();

        <R> R accept(ItemVisitor<R> visitor);
    }

    public static final class Physical implements Item {
        private final String name;
        private final long priceCents;
        private final int weightGrams;

        public Physical(String name, long priceCents, int weightGrams) {
            this.name = name;
            this.priceCents = priceCents;
            this.weightGrams = weightGrams;
        }

        public String name() { return name; }
        public long priceCents() { return priceCents; }
        public int weightGrams() { return weightGrams; }

        @Override
        public <R> R accept(ItemVisitor<R> visitor) {
            return visitor.visitPhysical(this);
        }
    }

    public static final class Digital implements Item {
        private final String name;
        private final long priceCents;

        public Digital(String name, long priceCents) {
            this.name = name;
            this.priceCents = priceCents;
        }

        public String name() { return name; }
        public long priceCents() { return priceCents; }

        @Override
        public <R> R accept(ItemVisitor<R> visitor) {
            return visitor.visitDigital(this);
        }
    }

    public static final class Service implements Item {
        private final String name;
        private final long priceCents;
        private final int hours;

        public Service(String name, long priceCents, int hours) {
            this.name = name;
            this.priceCents = priceCents;
            this.hours = hours;
        }

        public String name() { return name; }
        public long priceCents() { return priceCents; }
        public int hours() { return hours; }

        @Override
        public <R> R accept(ItemVisitor<R> visitor) {
            return visitor.visitService(this);
        }
    }

    public static final class GiftCard implements Item {
        private final long priceCents;

        public GiftCard(long cents) {
            this.priceCents = cents;
        }

        public String name() { return "Vale-presente"; }
        public long priceCents() { return priceCents; }

        @Override
        public <R> R accept(ItemVisitor<R> visitor) {
            return visitor.visitGiftCard(this);
        }
    }

    /** O tipo novo. Ao criar visitSubscription em ItemVisitor, o compilador aponta cada visitante que falta. */
    public static final class Subscription implements Item {
        private final String name;
        private final long monthlyCents;
        private final int months;
        private final int boxWeightGrams;

        public Subscription(String name, long monthlyCents, int months, int boxWeightGrams) {
            this.name = name;
            this.monthlyCents = monthlyCents;
            this.months = months;
            this.boxWeightGrams = boxWeightGrams;
        }

        public String name() { return name; }
        public long priceCents() { return monthlyCents; }
        public int months() { return months; }
        public int boxWeightGrams() { return boxWeightGrams; }

        @Override
        public <R> R accept(ItemVisitor<R> visitor) {
            return visitor.visitSubscription(this);
        }
    }
}
