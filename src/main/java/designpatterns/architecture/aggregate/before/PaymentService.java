package designpatterns.architecture.aggregate.before;

/** Cobra o que está no campo totalCents, esteja ele certo ou não. */
public class PaymentService {

    public void pay(Order order) {
        order.chargedCents = order.totalCents;
        order.status = "PAGO";
    }
}
