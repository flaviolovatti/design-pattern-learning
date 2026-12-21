package designpatterns.architecture.servicelayer.after;

import designpatterns.architecture.servicelayer.Actor;

import java.util.ArrayList;
import java.util.List;

/** Job de hora em hora: pergunta ao serviço quem expirou e pede o cancelamento de cada um, como o app pediria. */
public final class ExpireUnpaidJob {

    private final OrderService service;

    public ExpireUnpaidJob(OrderService service) {
        this.service = service;
    }

    public List<String> run() {
        List<String> log = new ArrayList<>();
        for (String id : service.expiredUnpaid(24)) {
            try {
                var r = service.cancel(id, "sem pagamento em 24 h", Actor.SYSTEM);
                log.add(id + " expirado, " + r.releasedUnits() + " unidade(s) de volta ao estoque");
            } catch (RuntimeException e) {
                log.add(id + " falhou: " + e.getMessage() + " (fica para a próxima rodada)");
            }
        }
        return log;
    }
}
