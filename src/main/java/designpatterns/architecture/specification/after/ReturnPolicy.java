package designpatterns.architecture.specification.after;

import static designpatterns.architecture.specification.after.OrderSpecs.defectReported;
import static designpatterns.architecture.specification.after.OrderSpecs.delivered;
import static designpatterns.architecture.specification.after.OrderSpecs.deliveredDaysAgo;
import static designpatterns.architecture.specification.after.OrderSpecs.deliveredWithin;
import static designpatterns.architecture.specification.after.OrderSpecs.personalized;
import static designpatterns.architecture.specification.after.OrderSpecs.vip;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;

/**
 * A política de devolução, num lugar só. A tela, a API e o job pedem a regra daqui.
 * vipExtended liga a mudança do cenário 3 (VIP com 30 dias de arrependimento).
 */
public final class ReturnPolicy {

    private final LocalDate today;
    private final boolean vipExtended;

    public ReturnPolicy(LocalDate today, boolean vipExtended) {
        this.today = today;
        this.vipExtended = vipExtended;
    }

    /** Direito de arrependimento: entregue há até 7 dias (30 para VIP, se ligado), exceto personalizados. */
    public Specification<Order> withdrawal() {
        Specification<Order> window = deliveredWithin(7, today);
        if (vipExtended) {
            window = window.or(vip().and(deliveredWithin(30, today)));
        }
        return delivered().and(personalized().not()).and(window).named("arrependimento");
    }

    /** Garantia: defeito reportado até 90 dias depois da entrega, personalizado ou não. */
    public Specification<Order> warranty() {
        return delivered().and(defectReported()).and(deliveredWithin(90, today)).named("garantia");
    }

    public Specification<Order> eligible() {
        return withdrawal().or(warranty());
    }

    /** Quem recebe o lembrete: arrependimento ainda aberto e no último dia (entregue há 6 dias). */
    public Specification<Order> lastDayReminder() {
        return withdrawal().and(deliveredDaysAgo(6, today));
    }
}
