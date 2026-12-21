package designpatterns.architecture.identitymap.before;

import designpatterns.architecture.identitymap.Customer;
import designpatterns.architecture.identitymap.CustomerFinder;
import designpatterns.architecture.identitymap.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Antes: cada find vai ao banco e monta um Customer novo. Três buscas do mesmo cliente na mesma
 * requisição são três SELECT e três objetos, cada um com a sua cópia do endereço e dos pontos.
 */
public final class CustomerMapper implements CustomerFinder {

    private final Database db;

    public CustomerMapper(Database db) {
        this.db = db;
    }

    @Override
    public Customer find(String id) {
        List<Map<String, Object>> rows = db.select("customers", "id = '" + id + "'", r -> r.get("id").equals(id));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("cliente não encontrado: " + id);
        }
        Map<String, Object> r = rows.get(0);
        return new Customer(id, (String) r.get("name"), (String) r.get("address"), (Integer) r.get("points"));
    }

    @Override
    public void save(Customer c) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("address", c.address());
        row.put("points", c.points());
        db.update("customers", "id = '" + c.id() + "'", r -> r.get("id").equals(c.id()), row);
    }
}
