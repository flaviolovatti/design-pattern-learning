package designpatterns.behavioral.memento.after;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * O zelador (caretaker): guarda os mementos e devolve o certo quando pedem. Não sabe o que há dentro
 * de nenhum deles: não consegue ler o desconto, os itens nem a aprovação.
 *
 * <p>Pode ter um limite de versões. Cada memento é uma cópia inteira da cotação, e um autosave a cada edição
 * sem limite cresce sem parar (veja o cenário 3 da demo).
 */
public final class QuoteHistory {

    private final int max;
    private final Deque<Quote.Memento> mementos = new ArrayDeque<>();

    public QuoteHistory() {
        this(Integer.MAX_VALUE);
    }

    public QuoteHistory(int max) {
        this.max = max;
    }

    public void checkpoint(Quote q, String label) {
        mementos.addLast(q.save(label));
        while (mementos.size() > max) mementos.removeFirst();
    }

    public void restore(Quote q, String label) {
        q.restore(find(label));
    }

    public Quote.Memento find(String label) {
        return mementos.stream().filter(m -> m.label().equals(label)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("não há versão \"" + label + "\" (o histórico guarda " + mementos.size() + ")"));
    }

    public List<String> labels() {
        return mementos.stream().map(Quote.Memento::label).toList();
    }

    /** Quantos itens de cotação estão guardados em todos os mementos somados. */
    public long retainedLines() {
        return mementos.stream().mapToLong(Quote.Memento::lineCount).sum();
    }
}
