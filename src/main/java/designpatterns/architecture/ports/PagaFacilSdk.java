package designpatterns.architecture.ports;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * O SDK do gateway PagaFácil, do jeito que ele vem: valor em reais (BigDecimal), resposta num Map
 * de strings e uma exceção quando o servidor (ou o sandbox dos testes) está fora do ar.
 */
public final class PagaFacilSdk {

    private boolean online = true;
    private final List<Long> charged = new ArrayList<>();

    public Map<String, String> charge(String cardToken, BigDecimal amountReais) {
        if (!online) {
            throw new IllegalStateException("PagaFácil: connection refused");
        }
        String id = "pf_" + (charged.size() + 1);
        boolean approved = !"tok_recusado".equals(cardToken);
        charged.add(approved ? amountReais.movePointRight(2).longValueExact() : 0L);
        return Map.of("status", approved ? "APPROVED" : "DENIED", "transaction_id", id);
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    /** O que o gateway de fato cobrou, em centavos (0 quando recusou). */
    public List<Long> charged() {
        return List.copyOf(charged);
    }
}
