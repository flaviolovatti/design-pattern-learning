package designpatterns.architecture.servicelayer.before;

import designpatterns.architecture.servicelayer.Shop;
import designpatterns.architecture.servicelayer.Shop.OrderRow;
import designpatterns.architecture.servicelayer.Status;

import java.util.ArrayList;
import java.util.List;

/** Job de hora em hora: cancela pedidos sem pagamento há mais de 24 h. Escrito por outro time, com outra cópia da regra. */
public final class ExpireUnpaidJob {

    private final Shop shop;

    public ExpireUnpaidJob(Shop shop) {
        this.shop = shop;
    }

    public List<String> run() {
        List<String> log = new ArrayList<>();
        for (OrderRow o : shop.orders()) {
            if (o.status == Status.AGUARDANDO_PAGAMENTO && o.hoursOld > 24) {
                shop.updateStatus(o.id, Status.CANCELADO);
                // falta liberar a reserva: as unidades ficam presas até alguém rodar um script
                // falta a auditoria e a transação
                shop.email(o.customer, "Pedido " + o.id + " cancelado por falta de pagamento");
                log.add(o.id + " expirado");
            }
        }
        return log;
    }
}
