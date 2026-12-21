package designpatterns.architecture.acl.before;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.Sample;
import designpatterns.architecture.acl.Sample.Request;
import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.LegacyBackend;
import designpatterns.architecture.acl.after.Migration;
import designpatterns.architecture.acl.after.NewBackend;

import java.util.Optional;

/**
 * A virada de uma vez: no sábado à noite, migração v1, sistema novo v1, ERP desligado.
 * Na segunda, as 200 requisições do dia vão todas para o novo. Ninguém comparou nada antes.
 * A "verdade" para conferir vem de uma cópia do ERP lida pelo ACL.
 */
public final class BigBangCutover {

    public record Tally(int requests, int notFound, int wrongTotal, int cancelFailed, int ok) {
        public int broken() {
            return notFound + wrongTotal + cancelFailed;
        }
    }

    public static Tally run() {
        LegacyErp erp = Sample.erp();
        NewBackend fresh = new NewBackend(1);
        Migration.v1(erp, fresh);
        LegacyBackend truth = new LegacyBackend(Sample.erp());
        int notFound = 0, wrong = 0, cancelFailed = 0, ok = 0;
        for (Request r : Sample.requests()) {
            switch (r.feature()) {
                case CONSULTA -> {
                    Optional<Order> got = fresh.find(r.orderId());
                    if (got.isEmpty()) {
                        notFound++;
                    } else if (!got.get().total().equals(truth.find(r.orderId()).orElseThrow().total())) {
                        wrong++;
                    } else {
                        ok++;
                    }
                }
                case CRIACAO -> ok++;   // criar funciona: é o que o time testou
                case CANCELAMENTO -> {
                    CancelResult res = fresh.cancel(r.orderId(), r.byStore() ? CancelReason.STORE : CancelReason.CUSTOMER);
                    if (!res.ok() && (res.message().startsWith("pedido não") || res.message().endsWith("não implementado"))) {
                        cancelFailed++;
                    } else {
                        ok++;
                    }
                }
            }
        }
        return new Tally(200, notFound, wrong, cancelFailed, ok);
    }

    private BigBangCutover() {
    }
}
