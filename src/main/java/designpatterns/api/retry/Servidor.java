package designpatterns.api.retry;

import java.util.HashMap;
import java.util.Map;

/** Um servidor de cobranças que processa o pedido mesmo quando a resposta se perde no caminho. */
public final class Servidor {

    public int cobrancasFeitas = 0;
    private final Map<String, String> jaProcessadas = new HashMap<>();
    private final boolean respeitaChave;

    public Servidor(boolean respeitaChave) {
        this.respeitaChave = respeitaChave;
    }

    public String cobrar(String chave) {
        if (respeitaChave && chave != null && jaProcessadas.containsKey(chave)) return jaProcessadas.get(chave);
        cobrancasFeitas++;
        String comprovante = "cob-" + cobrancasFeitas;
        if (chave != null) jaProcessadas.put(chave, comprovante);
        return comprovante;
    }
}
