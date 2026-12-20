package designpatterns.behavioral.memento.before;

import java.util.ArrayList;
import java.util.List;

/**
 * ANTES: a cotação, com todo o estado exposto por getters e setters.
 *
 * <p>Os setters existem para que {@link QuoteVersions} consiga salvar e restaurar versões. O preço é que
 * eles precisam aceitar qualquer coisa: {@link #setDiscountPct} não pode exigir aprovação, senão o restore
 * de uma versão aprovada falharia. A regra de negócio fica só em {@link #applyDiscount}, e qualquer código
 * que use o setter passa por fora dela.
 */
public class Quote {

    public static final int MAX_DISCOUNT_WITHOUT_APPROVAL = 15;

    private final String id;
    private List<Line> lines = new ArrayList<>();
    private int discountPct;
    private long totalCents;          // cache do total, recalculado a cada mudança
    private String approvedBy;        // campo criado em junho, depois do histórico de versões

    public Quote(String id) {
        this.id = id;
    }

    public void addLine(String sku, String description, int qty, long unitCents) {
        lines.add(new Line(sku, description, qty, unitCents));
        recalculate();
    }

    public void changeQty(String sku, int qty) {
        lines.stream().filter(l -> l.getSku().equals(sku)).findFirst().orElseThrow().setQty(qty);
        recalculate();
    }

    /** O caminho "certo": valida a alçada de desconto. */
    public void applyDiscount(int pct, String approvedBy) {
        if (pct > MAX_DISCOUNT_WITHOUT_APPROVAL && approvedBy == null) {
            throw new IllegalArgumentException("desconto acima de " + MAX_DISCOUNT_WITHOUT_APPROVAL + "% exige aprovação");
        }
        this.discountPct = pct;
        this.approvedBy = approvedBy;
        recalculate();
    }

    public void recalculate() {
        long subtotal = lines.stream().mapToLong(l -> l.getQty() * l.getUnitCents()).sum();
        totalCents = subtotal * (100 - discountPct) / 100;
    }

    /** O total que os itens e o desconto dão de verdade, sem olhar o cache. */
    public long realTotalCents() {
        long subtotal = lines.stream().mapToLong(l -> l.getQty() * l.getUnitCents()).sum();
        return subtotal * (100 - discountPct) / 100;
    }

    // Tudo abaixo existe para o histórico de versões funcionar.
    public String getId() { return id; }
    public List<Line> getLines() { return lines; }
    public void setLines(List<Line> lines) { this.lines = lines; }
    public int getDiscountPct() { return discountPct; }
    public void setDiscountPct(int discountPct) { this.discountPct = discountPct; }
    public long getTotalCents() { return totalCents; }
    public void setTotalCents(long totalCents) { this.totalCents = totalCents; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
}
