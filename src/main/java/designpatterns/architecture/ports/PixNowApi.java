package designpatterns.architecture.ports;

import java.util.ArrayList;
import java.util.List;

/**
 * O cliente do PixNow, o gateway novo: valor em centavos (long), nomes em português e status HTTP
 * em vez de exceção. 201 aprovado, 402 recusado, 503 fora do ar.
 */
public final class PixNowApi {

    public record Response(int status, String txid) {
    }

    private boolean online = true;
    private final List<Long> charged = new ArrayList<>();

    public Response cobrar(String token, long centavos) {
        if (!online) {
            return new Response(503, null);
        }
        if ("tok_recusado".equals(token)) {
            charged.add(0L);
            return new Response(402, null);
        }
        charged.add(centavos);
        return new Response(201, "pix_" + charged.size());
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public List<Long> charged() {
        return List.copyOf(charged);
    }
}
