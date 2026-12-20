package designpatterns.architecture.repository.before;

import designpatterns.architecture.repository.Database;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A tela "meus pedidos": lista os pedidos do cliente com a quantidade de itens. */
public final class AccountPage {

    private final Database db;

    public AccountPage(Database db) {
        this.db = db;
    }

    public List<String> lines(String customer) {
        List<String> out = new ArrayList<>();
        for (Map<String, Object> order : db.select("orders", "customer = '" + customer + "'", r -> r.get("customer").equals(customer))) {
            String id = (String) order.get("id");
            // uma consulta por pedido: o N+1
            int items = db.select("order_items", "order_id = '" + id + "'", r -> r.get("order_id").equals(id)).size();
            out.add(id + " · " + order.get("status") + " · " + items + " item(ns)");
        }
        return out;
    }
}
