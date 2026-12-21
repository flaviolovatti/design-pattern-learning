package designpatterns.architecture.outbox.before;

import designpatterns.architecture.outbox.Broker;
import designpatterns.architecture.outbox.BrokerTimeout;
import designpatterns.architecture.outbox.Crash;
import designpatterns.architecture.outbox.Database;
import designpatterns.architecture.outbox.DbException;
import designpatterns.architecture.outbox.Message;
import designpatterns.architecture.outbox.Order;
import designpatterns.architecture.outbox.Sample;

import java.util.Map;

/**
 * Dual write, versão 2, a "correção" de quem viu os órfãos: publica dentro da transação, antes do commit.
 * O broker não participa da transação do banco: se o commit não acontece (falha no último passo,
 * processo que cai), a mensagem já saiu e o estoque baixa por um pedido que não existe.
 */
public final class PublishInsideTransaction {

    private final Database db;
    private final Broker broker;

    public PublishInsideTransaction(Database db, Broker broker) {
        this.db = db;
        this.broker = broker;
    }

    public String place(Order o) {
        db.begin();
        try {
            db.insert("orders", o.id(), Map.of("id", o.id(), "status", "PAGO", "total_cents", o.totalCents()));
            publishWithRetry(new Message("evt-" + o.id(), "OrderPaid", o.id(), o.payload()));
            if (Sample.crashes(o)) {
                throw new Crash("depois do publish, antes do commit");
            }
            db.insert("loyalty", o.id(), Map.of("customer", o.customer(), "points", o.totalCents() / 100));
            db.commit();
            return "pago";
        } catch (DbException e) {
            db.rollback();   // desfaz o pedido; a mensagem não tem como voltar
            return "erro: " + e.getMessage();
        }
    }

    private void publishWithRetry(Message m) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                broker.publish(m);
                return;
            } catch (BrokerTimeout e) {
                // tenta de novo
            }
        }
    }
}
