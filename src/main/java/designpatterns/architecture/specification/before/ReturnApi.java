package designpatterns.architecture.specification.before;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;

/** A API que aceita ou recusa o pedido de devolução. Esta versão está certa, por enquanto. */
public final class ReturnApi {

    public boolean accept(Order o, LocalDate today) {
        if (o.status() != Order.Status.ENTREGUE) {
            return false;
        }
        long days = o.daysSinceDelivery(today);
        boolean withdrawal = !o.personalized() && days <= 7;
        boolean warranty = o.defectReported() && days <= 90;
        return withdrawal || warranty;
    }

    public String refusal(Order o) {
        return "pedido não elegível para devolução";   // o cliente não sabe por quê
    }
}
