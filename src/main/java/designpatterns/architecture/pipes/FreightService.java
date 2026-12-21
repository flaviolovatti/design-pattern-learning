package designpatterns.architecture.pipes;

/** Cotação de frete. Numa loja de verdade é uma chamada HTTP paga por consulta; aqui só contamos as chamadas. */
public final class FreightService {

    private int calls;

    /** @param cep só dígitos ou NNNNN-NNN; usa a região (primeiro dígito) e a quantidade */
    public long quoteCents(String cep, int qty) {
        calls++;
        return 1_500 + (cep.charAt(0) - '0') * 200L + qty * 100L;
    }

    public int calls() {
        return calls;
    }
}
