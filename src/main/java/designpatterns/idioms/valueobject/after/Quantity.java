package designpatterns.idioms.valueobject.after;

/** Depois: a quantidade do carrinho. Entre 1 e 999, ou não existe. */
public final class Quantity {

    public static final int MAX = 999;

    private final int value;

    private Quantity(int value) {
        this.value = value;
    }

    public static Quantity of(int value) {
        if (value < 1 || value > MAX) {
            throw new IllegalArgumentException("quantidade deve ser de 1 a " + MAX + ": " + value);
        }
        return new Quantity(value);
    }

    public int value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Quantity)) {
            return false;
        }
        return value == ((Quantity) o).value;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(value);
    }

    @Override
    public String toString() {
        return value + " un.";
    }
}
