package designpatterns.architecture.identitymap.modern;

import designpatterns.architecture.identitymap.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Moderno: o cliente como record imutável e um mapper que usa a sessão. Com records, ninguém
 * altera o objeto de outro serviço; a identidade passa a morar no mapa (a versão atual de cada
 * chave), e update() lê sempre essa versão antes de aplicar a mudança.
 */
public final class Customers {

    public record Customer(String id, String name, String address, int points) {

        public Customer withAddress(String newAddress) {
            return new Customer(id, name, newAddress, points);
        }

        public Customer addPoints(int n) {
            if (n <= 0) {
                throw new IllegalArgumentException("crédito precisa ser positivo");
            }
            return new Customer(id, name, address, points + n);
        }
    }

    private final Database db;
    private final Session session;

    public Customers(Database db, Session session) {
        this.db = db;
        this.session = session;
    }

    public Customer find(String id) {
        return session.get(key(id), this::load);
    }

    /** Lê a versão atual da sessão, aplica a mudança, guarda a nova versão e grava. */
    public Customer update(String id, UnaryOperator<Customer> change) {
        Customer next = change.apply(find(id));
        session.replace(key(id), next);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("address", next.address());
        row.put("points", next.points());
        db.update("customers", "id = '" + id + "'", r -> r.get("id").equals(id), row);
        return next;
    }

    private static Session.Key<Customer> key(String id) {
        return new Session.Key<>(Customer.class, id);
    }

    private Customer load(String id) {
        List<Map<String, Object>> rows = db.select("customers", "id = '" + id + "'", r -> r.get("id").equals(id));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("cliente não encontrado: " + id);
        }
        Map<String, Object> r = rows.get(0);
        return new Customer(id, (String) r.get("name"), (String) r.get("address"), (Integer) r.get("points"));
    }
}
