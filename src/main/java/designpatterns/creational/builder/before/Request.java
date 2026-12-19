package designpatterns.creational.builder.before;

import java.util.Map;

/**
 * ANTES (1): construtores telescópicos. Um construtor para cada combinação de parâmetros opcionais.
 *
 * <ul>
 *   <li>Na chamada, {@code new Request(url, "POST", 3, 30)} não diz qual número é o quê.
 *       Timeout e retries são ambos {@code int}: trocar a ordem compila.</li>
 *   <li>Para informar só o último opcional, é preciso passar todos os anteriores (com null ou zero).</li>
 *   <li>Cada opcional novo dobra a escada.</li>
 * </ul>
 */
public class Request {

    public final String url;
    public final String method;
    public final int timeoutSeconds;
    public final int retries;
    public final String body;
    public final Map<String, String> headers;

    public Request(String url) {
        this(url, "GET");
    }

    public Request(String url, String method) {
        this(url, method, 10);
    }

    public Request(String url, String method, int timeoutSeconds) {
        this(url, method, timeoutSeconds, 0);
    }

    public Request(String url, String method, int timeoutSeconds, int retries) {
        this(url, method, timeoutSeconds, retries, null, Map.of());
    }

    public Request(String url, String method, int timeoutSeconds, int retries, String body, Map<String, String> headers) {
        this.url = url;
        this.method = method;
        this.timeoutSeconds = timeoutSeconds;
        this.retries = retries;
        this.body = body;
        this.headers = headers;
    }

    @Override
    public String toString() {
        return method + " " + url + " timeout=" + timeoutSeconds + "s retries=" + retries;
    }
}
