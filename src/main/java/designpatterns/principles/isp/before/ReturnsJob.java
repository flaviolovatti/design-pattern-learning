package designpatterns.principles.isp.before;

import designpatterns.principles.isp.Backoffice;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/** Job noturno de devoluções: para cada canal, estorna as reclamações abertas e marca no backoffice. */
public final class ReturnsJob {

    private final Backoffice backoffice;

    public ReturnsJob(Backoffice backoffice) {
        this.backoffice = backoffice;
    }

    /** Recebe todos os canais: a interface diz que todos sabem devolver. */
    public void run(List<MarketplaceIntegration> channels) {
        for (MarketplaceIntegration channel : channels) {
            for (ReturnRequest r : channel.pendingReturns()) {
                channel.processReturn(r);
                backoffice.markRefunded(r);
            }
        }
    }
}
