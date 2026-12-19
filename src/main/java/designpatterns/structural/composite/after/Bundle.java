package designpatterns.structural.composite.after;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * O composto. Guarda filhos do tipo {@link CartItem} (produtos ou outros kits) e responde
 * às perguntas delegando a eles, recursivamente. O desconto do kit vale para toda a subárvore.
 *
 * <p>{@code add()} existe só aqui, e não na interface: é a escolha de "segurança" do GoF.
 * A alternativa, "transparência", põe {@code add()} em {@link CartItem} e faz a folha lançar exceção.
 */
public final class Bundle implements CartItem {

    private final String name;
    private final double discount;
    private final List<CartItem> children = new ArrayList<>();

    public Bundle(String name, double discount) {
        this.name = name;
        this.discount = discount;
    }

    public Bundle add(CartItem item) {
        if (item == this || (item instanceof Bundle b && b.contains(this))) {
            throw new IllegalArgumentException("ciclo: " + item.name() + " já contém " + name);
        }
        children.add(item);
        return this;
    }

    private boolean contains(CartItem target) {
        for (CartItem c : children) {
            if (c == target || (c instanceof Bundle b && b.contains(target))) return true;
        }
        return false;
    }

    public List<CartItem> children() {
        return Collections.unmodifiableList(children);
    }

    @Override public String name() { return name; }

    @Override
    public long cents() {
        long sum = 0;
        for (CartItem c : children) sum += c.cents();      // c pode ser folha ou outro kit: tanto faz
        return Math.round(sum * (1 - discount));
    }

    @Override
    public double kg() {
        return children.stream().mapToDouble(CartItem::kg).sum();
    }

    @Override
    public int units() {
        return children.stream().mapToInt(CartItem::units).sum();
    }

    @Override
    public void render(StringBuilder out, String indent) {
        out.append(indent).append("▾ ").append(name);
        if (discount > 0) out.append(" (-").append(Math.round(discount * 100)).append("%)");
        out.append("  ").append(designpatterns.common.Console.brl(cents())).append('\n');
        for (CartItem c : children) c.render(out, indent + "    ");
    }
}
