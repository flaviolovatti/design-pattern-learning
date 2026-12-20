package designpatterns.architecture.repository.after;

/** Atendimento: carrega o agregado, pede a mudança a ele e salva. Não sabe que existe banco. */
public final class SupportService {

    private final OrderRepository orders;

    public SupportService(OrderRepository orders) {
        this.orders = orders;
    }

    public String cancel(String orderId) {
        Order order = orders.findById(orderId).orElse(null);
        if (order == null) {
            return "pedido não encontrado";
        }
        try {
            order.cancel();
        } catch (IllegalStateException e) {
            return "recusado: " + e.getMessage();
        }
        orders.save(order);
        return "cancelado";
    }
}
