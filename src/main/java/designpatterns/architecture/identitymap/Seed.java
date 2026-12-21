package designpatterns.architecture.identitymap;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Popula o banco: 2.000 clientes (cliente-1 a cliente-2000) e 5 pedidos recentes da cliente-7,
 * Ana Souza, que mora na Rua das Flores, 17, e tem 1.200 pontos de fidelidade.
 */
public final class Seed {

    private Seed() {
    }

    public static final String CUSTOMER = "cliente-7";
    public static final String OLD_ADDRESS = "Rua das Flores, 17";
    public static final String NEW_ADDRESS = "Av. Paulista, 1000";
    public static final int POINTS = 1_200;
    public static final int CUSTOMERS = 2_000;

    public static Database database() {
        Database db = new Database();
        for (int i = 1; i <= CUSTOMERS; i++) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", "cliente-" + i);
            c.put("name", i == 7 ? "Ana Souza" : "Cliente " + i);
            c.put("address", i == 7 ? OLD_ADDRESS : "Rua " + i + ", " + (i % 300 + 1));
            c.put("points", i == 7 ? POINTS : (i * 37) % 900);
            db.insert("customers", c);
        }
        for (int i = 1; i <= 5; i++) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", "P-" + (2000 + i));
            o.put("customer", CUSTOMER);
            o.put("total_cents", 9_990L + i * 4_350L);
            o.put("ship_to", OLD_ADDRESS);
            db.insert("orders", o);
        }
        db.resetStats();
        return db;
    }
}
