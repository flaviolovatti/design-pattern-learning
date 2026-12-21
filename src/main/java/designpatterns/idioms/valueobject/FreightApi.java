package designpatterns.idioms.valueobject;

/**
 * A API de frete da transportadora, de mentira: aceita o CEP em qualquer formato, cobra
 * pela região (primeiro dígito) e conta as chamadas. Cada chamada leva 300 ms.
 */
public final class FreightApi {

    public static final int LATENCY_MS = 300;

    private int calls;

    public long quoteCents(String cep) {
        calls++;
        String digits = cep.replaceAll("\\D", "");
        int region = digits.isEmpty() ? 9 : digits.charAt(0) - '0';
        return 1_490 + region * 300L;
    }

    public int calls() {
        return calls;
    }
}
