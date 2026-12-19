package designpatterns.creational.builder.modern;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MODERNO (2): step builder. Cada passo devolve uma interface diferente, e cada interface só expõe
 * os métodos válidos naquele ponto. As regras viram tipos:
 * <ul>
 *   <li>não dá para chamar {@code build()} antes de escolher o método;</li>
 *   <li>{@code get()} leva para um passo que não tem {@code body()};</li>
 *   <li>{@code postWithRetry()} exige a chave de idempotência como argumento.</li>
 * </ul>
 * O erro que no builder comum aparece em {@code build()}, em runtime, aqui é erro de compilação.
 */
public final class StepBuilder {

    private StepBuilder() {
    }

    public record Spec(String url, String method, Map<String, String> headers, String body, Duration timeout, int retries) { }

    public interface MethodStep {
        OptionsStep get();
        BodyStep post();
        BodyStep postWithRetry(String idempotencyKey, int retries);
    }

    public interface BodyStep {
        OptionsStep json(String body);
    }

    public interface OptionsStep {
        OptionsStep header(String k, String v);
        OptionsStep timeout(Duration t);
        Spec build();
    }

    public static MethodStep to(String url) {
        return new Impl(url);
    }

    private static final class Impl implements MethodStep, BodyStep, OptionsStep {
        private final String url;
        private String method;
        private final Map<String, String> headers = new LinkedHashMap<>();
        private String body;
        private Duration timeout = Duration.ofSeconds(10);
        private int retries;

        Impl(String url) { this.url = url; }

        public OptionsStep get() { method = "GET"; return this; }
        public BodyStep post() { method = "POST"; return this; }

        public BodyStep postWithRetry(String key, int n) {
            method = "POST";
            retries = n;
            headers.put("Idempotency-Key", key);
            return this;
        }

        public OptionsStep json(String b) { body = b; headers.put("Content-Type", "application/json"); return this; }
        public OptionsStep header(String k, String v) { headers.put(k, v); return this; }
        public OptionsStep timeout(Duration t) { timeout = t; return this; }
        public Spec build() { return new Spec(url, method, Map.copyOf(headers), body, timeout, retries); }
    }
}
