package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** Fiscal: nota emitida para todo pedido pago, qualquer que seja o canal. */
public final class IssueInvoice implements EventHandler<OrderPaid> {

    private final Store.Invoices invoices;

    public IssueInvoice(Store.Invoices invoices) {
        this.invoices = invoices;
    }

    @Override
    public void handle(OrderPaid e) {
        invoices.issue(e.orderId(), e.totalCents());
    }
}
