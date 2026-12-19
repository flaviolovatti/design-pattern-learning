package designpatterns.structural.composite.after;

/** A folha. */
public record Product(String name, long cents, double kg) implements CartItem {

    @Override
    public int units() {
        return 1;
    }

    @Override
    public void render(StringBuilder out, String indent) {
        out.append(indent).append("• ").append(name).append("  ").append(designpatterns.common.Console.brl(cents)).append('\n');
    }
}
