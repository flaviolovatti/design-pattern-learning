package designpatterns.behavioral.memento.modern;

import java.util.ArrayList;
import java.util.List;

/**
 * MODERNO: a cotação imutável. Cada edição devolve uma cotação nova, e a cotação antiga continua valendo.
 * O memento deixa de existir como classe: a própria cotação é a foto.
 *
 * <p>Não há o que copiar ao salvar uma versão, e não há aliasing: nada muda no lugar. Os itens que não
 * mudaram são compartilhados entre versões (a mesma instância de {@link Line}), e só o item editado é novo.
 *
 * <p>A alçada de desconto vira tipo: {@link Discount.Standard} não aceita mais de 15%, e
 * {@link Discount.Approved} não existe sem quem aprovou. "18% sem aprovação" não compila nem roda.
 */
public record Quote(String id, List<Line> lines, Discount discount) {

    public record Line(String sku, String description, int qty, long unitCents) {
        public long subtotalCents() {
            return qty * unitCents;
        }

        public Line withQty(int qty) {
            return new Line(sku, description, qty, unitCents);
        }
    }

    public sealed interface Discount {
        int pct();

        record Standard(int pct) implements Discount {
            public Standard {
                if (pct < 0 || pct > 15) throw new IllegalArgumentException("desconto acima de 15% exige aprovação");
            }
        }

        record Approved(int pct, String by) implements Discount {
            public Approved {
                if (pct <= 15 || pct > 30) throw new IllegalArgumentException("aprovação vale para descontos de 16% a 30%");
                if (by == null || by.isBlank()) throw new IllegalArgumentException("desconto aprovado precisa de quem aprovou");
            }
        }
    }

    public Quote {
        lines = List.copyOf(lines);
    }

    public static Quote of(String id) {
        return new Quote(id, List.of(), new Discount.Standard(0));
    }

    public Quote withLine(Line line) {
        List<Line> copy = new ArrayList<>(lines);
        copy.add(line);
        return new Quote(id, copy, discount);
    }

    /** Lista nova, mas só o item editado é um objeto novo; os outros são as mesmas instâncias. */
    public Quote withQty(String sku, int qty) {
        List<Line> copy = new ArrayList<>(lines);
        int i = copy.stream().map(Line::sku).toList().indexOf(sku);
        if (i < 0) throw new IllegalArgumentException("sem item " + sku);
        copy.set(i, copy.get(i).withQty(qty));
        return new Quote(id, copy, discount);
    }

    public Quote withDiscount(Discount d) {
        return new Quote(id, lines, d);
    }

    public long totalCents() {
        long subtotal = lines.stream().mapToLong(Line::subtotalCents).sum();
        return subtotal * (100 - discount.pct()) / 100;
    }
}
