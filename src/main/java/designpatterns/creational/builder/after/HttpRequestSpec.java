package designpatterns.creational.builder.after;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * DEPOIS: o produto é imutável e só pode ser criado pelo {@link Builder}.
 *
 * <p>O builder resolve as três dores de uma vez:
 * <ul>
 *   <li>cada parâmetro tem nome na chamada ({@code .timeout(...)}, {@code .retries(...)});</li>
 *   <li>os opcionais têm padrão e podem vir em qualquer ordem;</li>
 *   <li>{@link Builder#build()} é o ponto único onde as regras <em>entre</em> campos são validadas.
 *       Depois dele, um objeto inválido não existe.</li>
 * </ul>
 */
public final class HttpRequestSpec {

    private static final Set<String> METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");

    private final String url;
    private final String method;
    private final Map<String, String> headers;
    private final String body;
    private final Duration timeout;
    private final int retries;

    private HttpRequestSpec(Builder b) {
        this.url = b.url;
        this.method = b.method;
        this.headers = Map.copyOf(b.headers);      // cópia defensiva: mexer no builder depois não altera o produto
        this.body = b.body;
        this.timeout = b.timeout;
        this.retries = b.retries;
    }

    /** O obrigatório vai no método de entrada; o resto é opcional e nomeado. */
    public static Builder builder(String url) {
        return new Builder(url);
    }

    /** Derivar uma variação sem alterar o original. */
    public Builder toBuilder() {
        Builder b = new Builder(url).method(method).timeout(timeout).retries(retries);
        b.headers.putAll(headers);
        b.body = body;
        return b;
    }

    public String url() { return url; }
    public String method() { return method; }
    public Map<String, String> headers() { return headers; }
    public String body() { return body; }
    public Duration timeout() { return timeout; }
    public int retries() { return retries; }

    @Override
    public String toString() {
        return method + " " + url + " timeout=" + timeout.toSeconds() + "s retries=" + retries
                + " headers=" + headers.keySet() + (body == null ? "" : " body=" + body.length() + "B");
    }

    public static final class Builder {
        private final String url;
        private String method = "GET";
        private final Map<String, String> headers = new LinkedHashMap<>();
        private String body;
        private Duration timeout = Duration.ofSeconds(10);
        private int retries = 0;

        private Builder(String url) {
            if (url == null || !url.startsWith("https://")) throw new IllegalArgumentException("url precisa ser https: " + url);
            this.url = url;
        }

        public Builder method(String m) { this.method = m.toUpperCase(); return this; }
        public Builder header(String k, String v) { headers.put(k, v); return this; }
        public Builder timeout(Duration t) { this.timeout = t; return this; }
        public Builder retries(int n) { this.retries = n; return this; }

        public Builder json(String body) {
            this.body = body;
            return header("Content-Type", "application/json");
        }

        public HttpRequestSpec build() {
            if (!METHODS.contains(method)) throw new IllegalStateException("método inválido: " + method);
            if (body != null && (method.equals("GET") || method.equals("DELETE"))) {
                throw new IllegalStateException(method + " não leva corpo");
            }
            if (timeout.isNegative() || timeout.isZero() || timeout.compareTo(Duration.ofMinutes(2)) > 0) {
                throw new IllegalStateException("timeout fora de (0, 2 min]: " + timeout);
            }
            if (retries < 0 || retries > 5) throw new IllegalStateException("retries fora de [0, 5]: " + retries);
            // regra que cruza três campos: só dá para verificar com o objeto inteiro em mãos
            if (retries > 0 && method.equals("POST") && !headers.containsKey("Idempotency-Key")) {
                throw new IllegalStateException("POST com retry exige Idempotency-Key (senão o retry pode cobrar duas vezes)");
            }
            return new HttpRequestSpec(this);
        }
    }
}
