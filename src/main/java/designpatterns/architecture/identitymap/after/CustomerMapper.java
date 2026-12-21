package designpatterns.architecture.identitymap.after;

import designpatterns.architecture.identitymap.Customer;
import designpatterns.architecture.identitymap.CustomerFinder;
import designpatterns.architecture.identitymap.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Depois: o find olha o mapa antes do banco. O primeiro find faz o SELECT e registra o objeto;
 * os seguintes devolvem a mesma instância. O objeto entra no mapa antes de qualquer referência
 * ser carregada, o que também faz um grafo com ciclo (cliente → pedidos → cliente) terminar.
 */
public final class CustomerMapper implements CustomerFinder {

    private final Database db;
    private final IdentityMap<Customer> loaded;

    public CustomerMapper(Database db, IdentityMap<Customer> loaded) {
        this.db = db;
        this.loaded = loaded;
    }

    @Override
    public Customer find(String id) {
        Customer known = loaded.get(id);
        if (known != null) {
            return known;
        }
        List<Map<String, Object>> rows = db.select("customers", "id = '" + id + "'", r -> r.get("id").equals(id));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("cliente não encontrado: " + id);
        }
        Map<String, Object> r = rows.get(0);
        Customer c = new Customer(id, (String) r.get("name"), (String) r.get("address"), (Integer) r.get("points"));
        loaded.put(id, c);
        return c;
    }

    @Override
    public void save(Customer c) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("address", c.address());
        row.put("points", c.points());
        db.update("customers", "id = '" + c.id() + "'", r -> r.get("id").equals(c.id()), row);
    }
}
