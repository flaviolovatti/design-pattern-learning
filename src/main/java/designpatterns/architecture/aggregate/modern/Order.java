package designpatterns.architecture.aggregate.modern;

import static designpatterns.common.Console.brl;

import java.util.ArrayList;
import java.util.List;

import designpatterns.architecture.aggregate.Coupon;
import designpatterns.architecture.aggregate.Product;

/**
 * O mesmo agregado como um record imutável. {@code decide} confere as invariantes e devolve
 * {@code Accepted(próximo estado, eventos) | Rejected(motivo)}; {@code apply} só aplica um evento já aceito.
 * O estado é a dobra dos eventos, e a versão é a posição no fluxo deles.
 */
public record Order(String id, List<Line> lines, Coupon coupon, Status status, long chargedCents, long version) {

    public static final int MAX_PER_PRODUCT = 5;

    public enum Status { ABERTO, PAGO }

    public record Line(String sku, String name, long unitCents, int qty) {
        long cents() {
            return unitCents * qty;
        }
    }

    public Order {
        lines = List.copyOf(lines);
    }

    public static Order open(String id) {
        return new Order(id, List.of(), null, Status.ABERTO, 0, 0);
    }

    // ---------- comandos, eventos e decisões ----------

    public sealed interface Command permits AddItem, ChangeQuantity, RemoveItem, ApplyCoupon, Pay { }
    public record AddItem(Product product, int qty) implements Command { }
    public record ChangeQuantity(String sku, int qty) implements Command { }
    public record RemoveItem(String sku) implements Command { }
    public record ApplyCoupon(Coupon coupon) implements Command { }
    public record Pay() implements Command { }

    public sealed interface Event permits ItemAdded, QuantityChanged, ItemRemoved, CouponApplied, CouponDropped, OrderPaid { }
    public record ItemAdded(String sku, String name, long unitCents, int qty) implements Event { }
    public record QuantityChanged(String sku, int qty) implements Event { }
    public record ItemRemoved(String sku) implements Event { }
    public record CouponApplied(Coupon coupon) implements Event { }
    public record CouponDropped(String code, String reason) implements Event { }
    public record OrderPaid(String order, long totalCents, List<Line> lines) implements Event { }

    public sealed interface Decision permits Accepted, Rejected { }
    public record Accepted(Order next, List<Event> events) implements Decision { }
    public record Rejected(String reason) implements Decision { }

    // ---------- decide: as invariantes ----------

    public Decision decide(Command c) {
        if (status != Status.ABERTO) {
            return new Rejected("pedido " + status + " não aceita alterações");
        }
        return switch (c) {
            case AddItem(Product p, int qty) -> {
                int total = qtyOf(p.sku()) + qty;
                if (qty <= 0) {
                    yield new Rejected("quantidade precisa ser positiva: " + qty);
                }
                yield total > MAX_PER_PRODUCT
                        ? new Rejected(p.name() + ": no máximo " + MAX_PER_PRODUCT + " unidades por produto (pedido: " + total + ")")
                        : accept(new ItemAdded(p.sku(), p.name(), p.priceCents(), qty));
            }
            case ChangeQuantity(String sku, int qty) when qtyOf(sku) == 0 -> new Rejected("o pedido não tem " + sku);
            case ChangeQuantity(String sku, int qty) when qty <= 0 -> new Rejected("quantidade precisa ser positiva: " + qty);
            case ChangeQuantity(String sku, int qty) when qty > MAX_PER_PRODUCT ->
                    new Rejected(nameOf(sku) + ": no máximo " + MAX_PER_PRODUCT + " unidades por produto (pedido: " + qty + ")");
            case ChangeQuantity(String sku, int qty) -> accept(new QuantityChanged(sku, qty));
            case RemoveItem(String sku) -> qtyOf(sku) == 0 ? new Rejected("o pedido não tem " + sku) : accept(new ItemRemoved(sku));
            case ApplyCoupon(Coupon cp) -> cp.validFor(subtotal())
                    ? accept(new CouponApplied(cp))
                    : new Rejected("cupom " + cp.code() + " pede subtotal mínimo de " + brl(cp.minCents()) + "; o pedido tem " + brl(subtotal()));
            case Pay() -> lines.isEmpty()
                    ? new Rejected("pedido sem itens não pode ser pago")
                    : accept(new OrderPaid(id, total(), lines));
        };
    }

    /** Aplica o evento e, se o cupom deixou de valer, acrescenta a retirada dele na mesma decisão. */
    private Decision accept(Event e) {
        List<Event> events = new ArrayList<>(List.of(e));
        Order next = apply(e);
        if (next.coupon != null && !next.coupon.validFor(next.subtotal())) {
            Event drop = new CouponDropped(next.coupon.code(),
                    "subtotal " + brl(next.subtotal()) + " abaixo do mínimo " + brl(next.coupon.minCents()));
            events.add(drop);
            next = next.apply(drop);
        }
        return new Accepted(next, List.copyOf(events));
    }

    // ---------- apply: sem regra, só a mudança ----------

    public Order apply(Event e) {
        long v = version + 1;
        return switch (e) {
            case ItemAdded(String sku, String name, long unit, int qty) -> {
                List<Line> out = new ArrayList<>();
                boolean merged = false;
                for (Line l : lines) {
                    if (l.sku().equals(sku)) {
                        out.add(new Line(sku, name, unit, l.qty() + qty));
                        merged = true;
                    } else {
                        out.add(l);
                    }
                }
                if (!merged) {
                    out.add(new Line(sku, name, unit, qty));
                }
                yield new Order(id, out, coupon, status, chargedCents, v);
            }
            case QuantityChanged(String sku, int qty) -> new Order(id,
                    lines.stream().map(l -> l.sku().equals(sku) ? new Line(sku, l.name(), l.unitCents(), qty) : l).toList(),
                    coupon, status, chargedCents, v);
            case ItemRemoved(String sku) -> new Order(id, lines.stream().filter(l -> !l.sku().equals(sku)).toList(),
                    coupon, status, chargedCents, v);
            case CouponApplied(Coupon cp) -> new Order(id, lines, cp, status, chargedCents, v);
            case CouponDropped d -> new Order(id, lines, null, status, chargedCents, v);
            case OrderPaid(String order, long totalCents, List<Line> paid) -> new Order(id, lines, coupon, Status.PAGO, totalCents, v);
        };
    }

    /** Reconstrói o pedido a partir dos eventos, na ordem em que foram aceitos. */
    public static Order replay(String id, List<Event> history) {
        Order o = open(id);
        for (Event e : history) {
            o = o.apply(e);
        }
        return o;
    }

    // ---------- leitura ----------

    public long subtotal() {
        return lines.stream().mapToLong(Line::cents).sum();
    }

    public long discount() {
        return coupon == null ? 0 : coupon.offCents();
    }

    public long total() {
        return subtotal() - discount();
    }

    private int qtyOf(String sku) {
        return lines.stream().filter(l -> l.sku().equals(sku)).mapToInt(Line::qty).sum();
    }

    private String nameOf(String sku) {
        return lines.stream().filter(l -> l.sku().equals(sku)).map(Line::name).findFirst().orElse(sku);
    }
}
