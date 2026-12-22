package designpatterns.integration.splitter.after;

import designpatterns.integration.splitter.Itens.Cotacao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Aggregator: junta as respostas pelo id de correlação e decide quando o grupo está completo. */
public final class Agregador {

    /**
     * O grupo fechado. Se faltam respostas, o maior prazo que chegou é só um piso: o item que não respondeu
     * pode ser justamente o mais lento.
     */
    public record Resultado(String correlacao, List<Cotacao> cotacoes, boolean completo, int prazoDias, int faltando) {
        public String prazoParaCliente() {
            return completo ? prazoDias + " dias"
                    : "pelo menos " + prazoDias + " dias (" + (faltando == 1 ? "falta 1 resposta" : "faltam " + faltando + " respostas") + ")";
        }
    }

    // <region aggregator>
    private final int esperadas;
    private final long limiteEspera;
    private final Map<String, Map<String, Cotacao>> grupos = new HashMap<>();   // correlação → sku → cotação
    private final Map<String, Long> inicio = new HashMap<>();

    public Agregador(int esperadas, long limiteEspera) {
        this.esperadas = esperadas;
        this.limiteEspera = limiteEspera;
    }

    /** Recebe uma resposta, em qualquer ordem. Duplicatas do mesmo item são ignoradas. */
    public Optional<Resultado> receber(Cotacao c, long agora) {
        inicio.putIfAbsent(c.correlacao(), agora);
        var grupo = grupos.computeIfAbsent(c.correlacao(), k -> new LinkedHashMap<>());
        grupo.putIfAbsent(c.sku(), c);
        return grupo.size() == esperadas ? Optional.of(fechar(c.correlacao(), true)) : Optional.empty();
    }

    /** Chamado pelo relógio: fecha com o que chegou se passou do limite. */
    public Optional<Resultado> verificarPrazo(String correlacao, long agora) {
        Long ini = inicio.get(correlacao);
        return ini != null && agora - ini >= limiteEspera ? Optional.of(fechar(correlacao, false)) : Optional.empty();
    }

    private Resultado fechar(String correlacao, boolean completo) {
        var cotacoes = new ArrayList<>(grupos.remove(correlacao).values());
        inicio.remove(correlacao);
        int prazo = cotacoes.stream().mapToInt(Cotacao::prazoDias).max().orElse(0);
        return new Resultado(correlacao, cotacoes, completo, prazo, esperadas - cotacoes.size());
    }
    // </region>
}
