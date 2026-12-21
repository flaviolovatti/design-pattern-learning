package designpatterns.architecture.identitymap.after;

import java.util.HashMap;
import java.util.Map;

/**
 * O Identity Map de Fowler: id → o objeto já carregado. Um por tipo e por sessão (requisição);
 * não é cache de aplicação: nasce no começo da requisição e morre com ela.
 */
public final class IdentityMap<T> {

    private final Map<String, T> byId = new HashMap<>();

    public T get(String id) {
        return byId.get(id);
    }

    public void put(String id, T object) {
        byId.put(id, object);
    }

    public int size() {
        return byId.size();
    }

    public void clear() {
        byId.clear();
    }
}
