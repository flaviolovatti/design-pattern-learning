package designpatterns.architecture.ports.after.core;

import java.util.Map;

/**
 * O caso de uso, o centro do hexágono. Só conhece as próprias portas: nenhum import de SDK,
 * banco, SMTP ou HTTP. A regra existe uma vez e vale para quem quer que chame.
 */
public final class PlaceOrder implements CheckoutUseCase {

    static final long SHIPPING_CENTS = 1990;
    static final long FREE_SHIPPING_FROM = 20000;

    private final Inventory inventory;
    private final PaymentGateway payments;
    private final OrderStore orders;
    private final Notifier notifier;

    public PlaceOrder(Inventory inventory, PaymentGateway payments, OrderStore orders, Notifier notifier) {
        this.inventory = inventory;
        this.payments = payments;
        this.orders = orders;
        this.notifier = notifier;
    }

    @Override
    public OrderResult place(PlaceOrderCommand c) {
        long subtotal = 0;
        for (Map.Entry<String, Integer> e : c.items().entrySet()) {
            if (inventory.available(e.getKey()) < e.getValue()) {
                return OrderResult.outOfStock(e.getKey());
            }
            subtotal += inventory.unitPriceCents(e.getKey()) * e.getValue();
        }
        long total = subtotal + shipping(subtotal);

        PaymentGateway.Charge charge = payments.charge(c.paymentToken(), total);
        switch (charge.status()) {
            case DECLINED:
                return OrderResult.declined(total);
            case UNAVAILABLE:
                return OrderResult.unavailable("gateway indisponível");
            default:
                break;
        }
        c.items().forEach(inventory::reserve);          // só depois de cobrar
        String id = orders.save(c.customer(), total, c.items());
        notifier.orderConfirmed(c.email(), id, total);
        return OrderResult.placed(id, total);
    }

    public static long shipping(long subtotalCents) {
        return subtotalCents >= FREE_SHIPPING_FROM ? 0 : SHIPPING_CENTS;
    }
}
