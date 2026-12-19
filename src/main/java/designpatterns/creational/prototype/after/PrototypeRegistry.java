package designpatterns.creational.prototype.after;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Registro de protótipos: guarda os originais prontos e entrega sempre uma cópia.
 * O original nunca sai daqui, então ninguém consegue alterá-lo por engano.
 */
public final class PrototypeRegistry {

    private final Map<String, Document> prototypes = new HashMap<>();

    public void register(String key, Document prototype) {
        prototypes.put(key, prototype.copy());
    }

    public Document create(String key) {
        Document p = prototypes.get(key);
        if (p == null) throw new IllegalArgumentException("modelo desconhecido: " + key);
        return p.copy();
    }

    public Set<String> keys() {
        return prototypes.keySet();
    }
}
