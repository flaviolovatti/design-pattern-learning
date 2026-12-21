package designpatterns.architecture.outbox.after;

import designpatterns.architecture.outbox.Crash;
import designpatterns.architecture.outbox.Database;
import designpatterns.architecture.outbox.DbException;
import designpatterns.architecture.outbox.Order;
import designpatterns.architecture.outbox.Sample;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O serviço de pedidos não fala com o broker. Grava o pedido e, na MESMA transação, uma linha na tabela
 * outbox com o evento. Ou as duas ficam, ou nenhuma: não existe "pago sem evento" nem "evento sem pedido".
 */
public final class OutboxOrderService {

    private final Database db;

    public OutboxOrderService(Database db) {
        this.db = db;
    }

    public String place(Order o) {
        db.begin();
        try {
            db.insert("orders", o.id(), Map.of("id", o.id(), "status", "PAGO", "total_cents", o.totalCents()));
            long seq = db.nextSequence();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("seq", seq);
            row.put("id", "M-" + seq);
            row.put("type", "OrderPaid");
            row.put("aggregate_id", o.id());
            row.put("payload", o.payload());
            row.put("status", "PENDENTE");
            row.put("attempts", 0);
            db.insert("outbox", "M-" + seq, row);
            db.insert("loyalty", o.id(), Map.of("customer", o.customer(), "points", o.totalCents() / 100));
            db.commit();
        } catch (DbException e) {
            db.rollback();   // o pedido e a linha do outbox voltam juntos
            return "erro: " + e.getMessage();
        }
        if (Sample.crashes(o)) {
            throw new Crash("depois do commit");   // tanto faz: o evento já está no banco
        }
        return "pago";
    }
}
