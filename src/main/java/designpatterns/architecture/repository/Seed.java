package designpatterns.architecture.repository;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Popula o banco: 20 pedidos da cliente-7 (P-1001 a P-1020) e 10 de outros clientes.
 * Status: a cada 3 pedidos um ENVIADO, o P-1007 CANCELADO, o resto PAGO.
 */
public final class Seed {

    private Seed() {
    }

    public static final String CUSTOMER = "cliente-7";

    public static Database database() {
        Database db = new Database();
        for (int i = 1; i <= 30; i++) {
            String id = "P-" + (1000 + i);
            int itemCount = 1 + i % 3;
            long total = 0;
            for (int j = 1; j <= itemCount; j++) {
                long price = 5_000 + (i * j * 1_237L) % 20_000;
                total += price;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("order_id", id);
                item.put("sku", "SKU-" + (100 + (i * 7 + j) % 50));
                item.put("qty", 1);
                item.put("price_cents", price);
                db.insert("order_items", item);
            }
            Map<String, Object> order = new LinkedHashMap<>();
            order.put("id", id);
            order.put("customer", i <= 20 ? CUSTOMER : "cliente-" + (i % 4 + 1));
            order.put("status", i == 7 ? "CANCELADO" : i % 3 == 0 ? "ENVIADO" : "PAGO");
            order.put("total_cents", total);
            order.put("address", "Rua das Flores, " + (10 + i));
            order.put("version", 1L);
            db.insert("orders", order);
        }
        db.resetStats();
        return db;
    }
}
