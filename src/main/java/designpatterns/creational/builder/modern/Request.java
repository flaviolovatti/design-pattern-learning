package designpatterns.creational.builder.modern;

import java.time.Duration;
import java.util.Map;

/**
 * MODERNO (1): record com construtor compacto e "withers".
 *
 * <p>Para objetos pequenos, um record dispensa o builder: o construtor compacto valida e faz a cópia defensiva,
 * e os métodos {@code withX} derivam variações. O que se perde: na criação, os parâmetros voltam a ser
 * posicionais. Com mais de 4 ou 5 campos, ou vários do mesmo tipo, o builder volta a valer a pena.
 */
public record Request(String url, String method, Map<String, String> headers, Duration timeout, int retries) {

    public Request {
        if (!url.startsWith("https://")) throw new IllegalArgumentException("url precisa ser https");
        headers = Map.copyOf(headers);
        if (retries < 0 || retries > 5) throw new IllegalArgumentException("retries fora de [0, 5]");
    }

    public static Request get(String url) {
        return new Request(url, "GET", Map.of(), Duration.ofSeconds(10), 0);
    }

    public Request withTimeout(Duration t) { return new Request(url, method, headers, t, retries); }
    public Request withRetries(int n) { return new Request(url, method, headers, timeout, n); }

    public Request withHeader(String k, String v) {
        var h = new java.util.HashMap<>(headers);
        h.put(k, v);
        return new Request(url, method, h, timeout, retries);
    }
}
