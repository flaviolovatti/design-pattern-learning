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
 * Dual write, versão 1: grava o pedido, faz commit e depois publica. Se o processo cai entre o commit
 * e o publish, o pedido está pago e ninguém do estoque fica sabendo. Se o publish dá timeout, tenta de novo,
 * e o broker pode ficar com duas cópias.
 */
public final class PublishAfterCommit {

    private final Database db;
    private final Broker broker;
    private int retries;

    public PublishAfterCommit(Database db, Broker broker) {
        this.db = db;
        this.broker = broker;
    }

    public String place(Order o) {
        db.begin();
        try {
            db.insert("orders", o.id(), Map.of("id", o.id(), "status", "PAGO", "total_cents", o.totalCents()));
            db.insert("loyalty", o.id(), Map.of("customer", o.customer(), "points", o.totalCents() / 100));
            db.commit();
        } catch (DbException e) {
            db.rollback();
            return "erro: " + e.getMessage();
        }
        if (Sample.crashes(o)) {
            throw new Crash("depois do commit, antes do publish");
        }
        Message m = new Message("evt-" + o.id(), "OrderPaid", o.id(), o.payload());
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                broker.publish(m);
                return "pago";
            } catch (BrokerTimeout e) {
                retries++;   // não sabemos se gravou: na dúvida, publica de novo
            }
        }
        return "pago, evento não confirmado";
    }

    public int retries() {
        return retries;
    }
}
