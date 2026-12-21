package designpatterns.principles.srp.after;

import designpatterns.principles.srp.Sample.RawOrder;

import java.util.List;

/**
 * O pedido: os dados e os fatos que todo mundo compartilha (quanto foi cobrado, quanto o cupom tirou).
 * Não calcula imposto, não grava, não manda e-mail.
 */
public final class Order {

    private final String id;
    private final String customer;
    private final String email;
    private final List<Line> lines;

    public Order(String id, String customer, String email, List<Line> lines) {
        this.id = id;
        this.customer = customer;
        this.email = email;
        this.lines = List.copyOf(lines);
    }

    public static Order from(RawOrder raw) {
        return new Order(raw.id(), raw.customer(), raw.email(),
                raw.lines().stream().map(l -> new Line(l.sku(), l.qty(), l.priceCents(), l.couponCents())).toList());
    }

    public long chargedCents() {
        return lines.stream().mapToLong(Line::chargedCents).sum();
    }

    public long couponCents() {
        return lines.stream().mapToLong(Line::couponCents).sum();
    }

    public String id() { return id; }
    public String customer() { return customer; }
    public String email() { return email; }
    public List<Line> lines() { return lines; }
}
