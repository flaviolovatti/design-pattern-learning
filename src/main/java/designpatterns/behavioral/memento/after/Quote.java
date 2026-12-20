package designpatterns.behavioral.memento.after;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DEPOIS: a cotação é o originador. Só ela sabe tirar uma foto de si mesma ({@link #save}) e voltar
 * para uma foto ({@link #restore}). Não há setters: o estado só muda pelas operações de negócio,
 * que validam as regras.
 *
 * <p>O {@link Memento} é opaco para todo mundo menos para a cotação. Os campos são privados, e a cotação
 * consegue lê-los só porque a classe está aninhada nela. Quem guarda o memento ({@link QuoteHistory})
 * não sabe o que tem dentro, e por isso não precisa mudar quando a cotação ganha um campo novo.
 */
public final class Quote {

    public static final int MAX_DISCOUNT_WITHOUT_APPROVAL = 15;

    /** A visão pública de um item: um record imutável, desconectado do estado interno. */
    public record LineView(String sku, String description, int qty, long unitCents) {
        public long subtotalCents() {
            return qty * unitCents;
        }
    }

    /** O item interno, mutável. Nunca sai da cotação nem do memento. */
    private static final class Line {
        final String sku;
        final String description;
        int qty;
        final long unitCents;

        Line(String sku, String description, int qty, long unitCents) {
            this.sku = sku;
            this.description = description;
            this.qty = qty;
            this.unitCents = unitCents;
        }

        Line copy() {
            return new Line(sku, description, qty, unitCents);
        }
    }

    private final String id;
    private final List<Line> lines = new ArrayList<>();
    private int discountPct;
    private String approvedBy;

    public Quote(String id) {
        this.id = id;
    }

    public void addLine(String sku, String description, int qty, long unitCents) {
        lines.add(new Line(sku, description, qty, unitCents));
    }

    public void changeQty(String sku, int qty) {
        lines.stream().filter(l -> l.sku.equals(sku)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("sem item " + sku)).qty = qty;
    }

    public void applyDiscount(int pct, String approvedBy) {
        if (pct > MAX_DISCOUNT_WITHOUT_APPROVAL && approvedBy == null) {
            throw new IllegalArgumentException("desconto acima de " + MAX_DISCOUNT_WITHOUT_APPROVAL + "% exige aprovação");
        }
        this.discountPct = pct;
        this.approvedBy = approvedBy;
    }

    /** Calculado sempre: não há cache para ficar desatualizado. */
    public long totalCents() {
        long subtotal = lines.stream().mapToLong(l -> l.qty * l.unitCents).sum();
        return subtotal * (100 - discountPct) / 100;
    }

    public String id() { return id; }
    public int discountPct() { return discountPct; }
    public Optional<String> approvedBy() { return Optional.ofNullable(approvedBy); }

    public List<LineView> lines() {
        return lines.stream().map(l -> new LineView(l.sku, l.description, l.qty, l.unitCents)).toList();
    }

    /** Tira a foto. Cópia profunda: editar a cotação depois não altera o memento. */
    public Memento save(String label) {
        return new Memento(this, label);
    }

    /**
     * Volta para a foto. Copia os itens de novo, para que o memento continue intacto e possa ser restaurado
     * outra vez. Recusa memento de outra cotação.
     */
    public void restore(Memento m) {
        if (!m.quoteId.equals(id)) {
            throw new IllegalArgumentException("o memento \"" + m.label + "\" é da cotação " + m.quoteId + ", não da " + id);
        }
        lines.clear();
        m.lines.forEach(l -> lines.add(l.copy()));
        discountPct = m.discountPct;
        approvedBy = m.approvedBy;
    }

    /**
     * O memento. Imutável, com campos privados e construtor privado: só a cotação cria e só a cotação lê.
     * Para fora, expõe apenas o rótulo e o tamanho (para o histórico decidir o que descartar).
     */
    public static final class Memento {
        private final String quoteId;
        private final String label;
        private final List<Line> lines;
        private final int discountPct;
        private final String approvedBy;

        private Memento(Quote q, String label) {
            this.quoteId = q.id;
            this.label = label;
            this.lines = q.lines.stream().map(Line::copy).toList();
            this.discountPct = q.discountPct;
            this.approvedBy = q.approvedBy;
        }

        public String label() { return label; }
        public int lineCount() { return lines.size(); }
    }
}
