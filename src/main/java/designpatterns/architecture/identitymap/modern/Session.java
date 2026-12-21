package designpatterns.architecture.identitymap.modern;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Moderno: um Identity Map para todos os tipos, com chave tipada, e escopo explícito.
 * Abra com try-with-resources; o close() limpa o mapa e qualquer uso depois dele falha,
 * então nada carregado numa requisição chega à seguinte.
 */
public final class Session implements AutoCloseable {

    /** Cliente "42" e pedido "42" são chaves diferentes; o tipo também diz o que o get devolve. */
    public record Key<T>(Class<T> type, String id) { }

    private final Map<Key<?>, Object> loaded = new HashMap<>();
    private boolean open = true;

    private Session() {
    }

    public static Session open() {
        return new Session();
    }

    /**
     * Devolve o objeto da sessão ou carrega com o loader. O loader não pode abrir outra chave
     * desta sessão (computeIfAbsent não aceita mudar o mapa por dentro): para grafos com ciclo,
     * use get + put como no after.
     */
    public <T> T get(Key<T> key, Function<String, T> loader) {
        ensureOpen();
        return key.type().cast(loaded.computeIfAbsent(key, k -> loader.apply(k.id())));
    }

    /** Com objetos imutáveis, mudar é trocar a versão que a sessão guarda para aquela chave. */
    public <T> void replace(Key<T> key, T value) {
        ensureOpen();
        loaded.put(key, key.type().cast(value));
    }

    public int size() {
        return loaded.size();
    }

    @Override
    public void close() {
        loaded.clear();
        open = false;
    }

    private void ensureOpen() {
        if (!open) {
            throw new IllegalStateException("sessão fechada: o mapa era da requisição anterior");
        }
    }
}
