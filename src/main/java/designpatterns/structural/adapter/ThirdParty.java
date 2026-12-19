package designpatterns.structural.adapter;

import java.util.HashMap;
import java.util.Map;

/**
 * Os adaptados (adaptees): dois SDKs de terceiros que não podemos alterar. Cada um tem
 * a sua unidade de valor, os seus códigos de retorno e o seu jeito de falhar.
 */
public final class ThirdParty {

    private ThirdParty() {
    }

    /** Recebe o valor em reais como double e responde com códigos ISO 8583 em String. */
    public static final class PagFacilSdk {
        public final Map<String, String> seen = new HashMap<>();
        public long lastChargedCents;
        public boolean down;

        public String autorizar(String token, double valorEmReais, String pedido) throws java.io.IOException {
            if (down) throw new java.io.IOException("connect timed out");
            if (seen.containsKey(pedido)) return seen.get(pedido);           // idempotência pelo "pedido"
            lastChargedCents = (long) (valorEmReais * 100);                  // o SDK trunca
            String code = token.endsWith("0000") ? "51" : "00";             // 51 = saldo insuficiente
            String resp = code + "|PF-" + Math.abs(pedido.hashCode() % 100000);
            seen.put(pedido, resp);
            return resp;
        }
    }

    /** Cliente gerado de um WSDL antigo: valor em centavos como String, resposta num mapa, erro como campo. */
    public static final class LegacyBankClient {
        public long lastChargedCents;

        public Map<String, String> executeSale(Map<String, String> request) {
            lastChargedCents = Long.parseLong(request.get("AMOUNT_CENTS"));
            if (request.get("CARD").endsWith("0000")) return Map.of("STATUS", "REJ", "MSG", "INSUFFICIENT_FUNDS");
            return Map.of("STATUS", "OK", "NSU", "LB" + request.get("REF").length() + "77");
        }
    }
}
