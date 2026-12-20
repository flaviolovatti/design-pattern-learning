package designpatterns.behavioral.visitor.before;

/**
 * Os tipos de item de um pedido, antes do Visitor: classes que só guardam dados.
 * Cada operação (imposto, embalagem, e-mail) descobre o tipo com instanceof, em outra classe.
 */
public final class Items {

    private Items() {
    }

    public abstract static class Item {
        private final String name;
        private final long priceCents;

        protected Item(String name, long priceCents) {
            this.name = name;
            this.priceCents = priceCents;
        }

        public String name() {
            return name;
        }

        public long priceCents() {
            return priceCents;
        }
    }

    public static final class Physical extends Item {
        private final int weightGrams;

        public Physical(String name, long priceCents, int weightGrams) {
            super(name, priceCents);
            this.weightGrams = weightGrams;
        }

        public int weightGrams() {
            return weightGrams;
        }
    }

    public static final class Digital extends Item {
        public Digital(String name, long priceCents) {
            super(name, priceCents);
        }
    }

    public static final class Service extends Item {
        private final int hours;

        public Service(String name, long priceCents, int hours) {
            super(name, priceCents);
            this.hours = hours;
        }

        public int hours() {
            return hours;
        }
    }

    public static final class GiftCard extends Item {
        public GiftCard(long cents) {
            super("Vale-presente", cents);
        }
    }

    /**
     * O tipo novo: assinatura mensal com uma caixa física por mês. Cobra a primeira mensalidade agora.
     * Compila sem tocar em nenhuma das operações, e é esse o problema.
     */
    public static final class Subscription extends Item {
        private final int months;
        private final int boxWeightGrams;

        public Subscription(String name, long monthlyCents, int months, int boxWeightGrams) {
            super(name, monthlyCents);
            this.months = months;
            this.boxWeightGrams = boxWeightGrams;
        }

        public int months() {
            return months;
        }

        public int boxWeightGrams() {
            return boxWeightGrams;
        }
    }
}
