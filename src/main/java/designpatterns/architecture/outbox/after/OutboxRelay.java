package designpatterns.architecture.outbox.after;

import designpatterns.architecture.outbox.Broker;
import designpatterns.architecture.outbox.BrokerTimeout;
import designpatterns.architecture.outbox.BrokerUnavailable;
import designpatterns.architecture.outbox.Database;
import designpatterns.architecture.outbox.Message;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * O relay (ou poller): lê as linhas PENDENTE do outbox em ordem de sequência, publica cada uma e marca
 * como ENVIADO. Se o publish falha ou dá timeout, a linha continua pendente e volta na próxima rodada.
 * Por isso a entrega é "pelo menos uma vez": um timeout com a mensagem já gravada vira uma cópia a mais.
 */
public final class OutboxRelay {

    private final Database db;
    private final Broker broker;
    private int published;
    private int failures;
    private int rounds;

    public OutboxRelay(Database db, Broker broker) {
        this.db = db;
        this.broker = broker;
    }

    /** Uma rodada: SELECT ... WHERE status = 'PENDENTE' ORDER BY seq LIMIT batch. Devolve quantas enviou. */
    public int pollOnce(int batch) {
        rounds++;
        List<Map<String, Object>> pending = db.select("outbox", r -> "PENDENTE".equals(r.get("status")),
                Comparator.comparingLong(r -> (Long) r.get("seq")));
        int sent = 0;
        for (Map<String, Object> row : pending.subList(0, Math.min(batch, pending.size()))) {
            String id = (String) row.get("id");
            try {
                broker.publish(new Message(id, (String) row.get("type"), (String) row.get("aggregate_id"), (String) row.get("payload")));
                db.update("outbox", id, Map.of("status", "ENVIADO"));
                published++;
                sent++;
            } catch (BrokerTimeout | BrokerUnavailable e) {
                failures++;
                db.update("outbox", id, Map.of("attempts", (Integer) row.get("attempts") + 1));
                break;   // para aqui e mantém a ordem: a próxima rodada recomeça desta linha
            }
        }
        return sent;
    }

    /** Roda até esvaziar o outbox (ou desistir depois de muitas rodadas). */
    public void drain(int batch) {
        for (int i = 0; i < 1_000 && pending() > 0; i++) {
            pollOnce(batch);
        }
    }

    public int pending() {
        return db.select("outbox", r -> "PENDENTE".equals(r.get("status")), (a, b) -> 0).size();
    }

    public int published() {
        return published;
    }

    public int failures() {
        return failures;
    }

    public int rounds() {
        return rounds;
    }
}
