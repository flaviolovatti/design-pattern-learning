package designpatterns.creational.builder.before;

import java.util.HashMap;
import java.util.Map;

/**
 * ANTES (2): JavaBean. Construtor vazio e um setter por campo. Lê bem na chamada, mas:
 *
 * <ul>
 *   <li>o objeto existe e pode ser usado pela metade (sem URL);</li>
 *   <li>é mutável: quem reaproveita um "modelo" compartilhado altera o de todo mundo;</li>
 *   <li>não há um momento em que as regras entre campos são verificadas (GET com corpo, por exemplo).</li>
 * </ul>
 */
public class RequestBean {

    private String url;
    private String method = "GET";
    private int timeoutSeconds = 10;
    private final Map<String, String> headers = new HashMap<>();
    private String body;

    public void setUrl(String url) { this.url = url; }
    public void setMethod(String method) { this.method = method; }
    public void setTimeoutSeconds(int t) { this.timeoutSeconds = t; }
    public void setBody(String body) { this.body = body; }
    public void addHeader(String k, String v) { headers.put(k, v); }

    public Map<String, String> getHeaders() { return headers; }

    public String send() {
        return method + " " + url.toLowerCase() + " " + headers.keySet();   // NPE se url não foi setada
    }
}
