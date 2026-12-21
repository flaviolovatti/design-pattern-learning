package designpatterns.architecture.aggregate.after;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import designpatterns.architecture.aggregate.Coupon;

/**
 * Raiz do agregado Pedido. Os itens são privados e só mudam por estes métodos, que conferem as invariantes
 * antes de mudar o estado. O total é calculado, nunca gravado. Cliente e produtos entram por id.
 */
public final class Order {

    public static final int MAX_PER_PRODUCT = 5;

    public enum Status { ABERTO, PAGO, ESTORNADO }

    /** Foto imutável de uma linha, para quem está fora do agregado. */
    public record Line(ProductId product, String name, Money unitPrice, int quantity) { }

    private final OrderId id;
    private final CustomerId customer;
    private final Map<ProductId, OrderLine> lines = new LinkedHashMap<>();
    private Coupon coupon;
    private Status status = Status.ABERTO;
    private Money charged = Money.ZERO;
    private long version;
    private final List<OrderEvent> events = new ArrayList<>();

    public Order(OrderId id, CustomerId customer) {
        this.id = id;
        this.customer = customer;
    }

    // ---------- comandos ----------

    public void adicionarItem(ProductId product, String name, Money unitPrice, int quantity) {
        requireOpen();
        requirePositive(quantity);
        OrderLine line = lines.get(product);
        int total = (line == null ? 0 : line.quantity()) + quantity;
        requireLimit(name, total);
        if (line == null) {
            lines.put(product, new OrderLine(product, name, unitPrice, quantity));
        } else {
            line.changeQuantity(total);
        }
    }

    public void alterarQuantidade(ProductId product, int quantity) {
        requireOpen();
        OrderLine line = existing(product);
        requirePositive(quantity);
        requireLimit(line.name(), quantity);
        line.changeQuantity(quantity);
        revalidateCoupon();
    }

    public void removerItem(ProductId product) {
        requireOpen();
        existing(product);
        lines.remove(product);
        revalidateCoupon();
    }

    public void aplicarCupom(Coupon c) {
        requireOpen();
        if (!c.validFor(subtotal().cents())) {
            throw new DomainException("cupom " + c.code() + " pede subtotal mínimo de " + Money.of(c.minCents())
                    + "; o pedido tem " + subtotal());
        }
        coupon = c;
    }

    public void pagar() {
        requireOpen();
        if (lines.isEmpty()) {
            throw new DomainException("pedido sem itens não pode ser pago");
        }
        charged = total();
        status = Status.PAGO;
        events.add(new OrderEvent.OrderPaid(id, customer, linhas(), charged));
    }

    /** Compensação: o pagamento volta quando outro agregado (o estoque) não consegue cumprir a parte dele. */
    public void estornar(String reason) {
        if (status != Status.PAGO) {
            throw new DomainException("só um pedido PAGO pode ser estornado; este está " + status);
        }
        status = Status.ESTORNADO;
        events.add(new OrderEvent.OrderRefunded(id, charged, reason));
    }

    // ---------- invariantes ----------

    private void requireOpen() {
        if (status != Status.ABERTO) {
            throw new DomainException("pedido " + status + " não aceita alterações");
        }
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new DomainException("quantidade precisa ser positiva: " + quantity);
        }
    }

    private static void requireLimit(String name, int quantity) {
        if (quantity > MAX_PER_PRODUCT) {
            throw new DomainException(name + ": no máximo " + MAX_PER_PRODUCT + " unidades por produto (pedido: " + quantity + ")");
        }
    }

    private OrderLine existing(ProductId product) {
        OrderLine line = lines.get(product);
        if (line == null) {
            throw new DomainException("o pedido não tem " + product);
        }
        return line;
    }

    /** Itens e cupom são uma regra só, por isso moram no mesmo agregado: mexeu num, confere o outro. */
    private void revalidateCoupon() {
        if (coupon != null && !coupon.validFor(subtotal().cents())) {
            events.add(new OrderEvent.CouponRemoved(id, coupon.code(),
                    "subtotal " + subtotal() + " abaixo do mínimo " + Money.of(coupon.minCents())));
            coupon = null;
        }
    }

    // ---------- leitura ----------

    public Money subtotal() {
        Money sum = Money.ZERO;
        for (OrderLine l : lines.values()) {
            sum = sum.plus(l.amount());
        }
        return sum;
    }

    public Money desconto() {
        return coupon == null ? Money.ZERO : Money.of(coupon.offCents());
    }

    public Money total() {
        return subtotal().minus(desconto());
    }

    public List<Line> linhas() {
        return lines.values().stream().map(OrderLine::view).toList();
    }

    public OrderId id() {
        return id;
    }

    public CustomerId customer() {
        return customer;
    }

    public Coupon coupon() {
        return coupon;
    }

    public Status status() {
        return status;
    }

    public Money charged() {
        return charged;
    }

    public long version() {
        return version;
    }

    void markSaved() {
        version++;
    }

    public List<OrderEvent> pullEvents() {
        List<OrderEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    /** Entidade: igualdade pela identidade, não pelos campos. */
    @Override
    public boolean equals(Object o) {
        return o instanceof Order other && other.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
