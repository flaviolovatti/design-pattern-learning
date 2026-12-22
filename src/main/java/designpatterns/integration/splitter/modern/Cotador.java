package designpatterns.integration.splitter.modern;

import designpatterns.integration.splitter.Itens.Item;
import designpatterns.integration.splitter.Itens.Pedido;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

/** Splitter e Aggregator com CompletableFuture: cada parte é uma tarefa, e o agregador espera todas com um prazo. */
public final class Cotador {

    private Cotador() {
    }

    // <region modern>
    public sealed interface Parte {
        record Pronta(Item item, int prazoDias) implements Parte { }

        record Falhou(Item item, String motivo) implements Parte { }
    }

    public record Resposta(List<Parte> partes, boolean completa) {
        /** O maior prazo entre as partes que responderam. Com partes faltando, é um piso, não o prazo do pedido. */
        public int prazoMinimo() {
            return partes.stream().mapToInt(p -> p instanceof Parte.Pronta pr ? pr.prazoDias() : 0).max().orElse(0);
        }

        public String prazoParaCliente() {
            if (completa) return prazoMinimo() + " dias";
            String semResposta = partes.stream().filter(p -> p instanceof Parte.Falhou).map(p -> ((Parte.Falhou) p).item().sku())
                    .collect(java.util.stream.Collectors.joining(", "));
            return "pelo menos " + prazoMinimo() + " dias (sem prazo de: " + semResposta + ")";
        }
    }

    /** O pool é de quem chama, como no exemplo 45: chamadas que bloqueiam não devem ocupar o pool comum. */
    public static Resposta cotar(Pedido pedido, Function<Item, Integer> fornecedor, long limiteMs, Executor pool) {
        List<CompletableFuture<Parte>> futuros = pedido.itens().stream()
                .map(item -> CompletableFuture.supplyAsync(() -> (Parte) new Parte.Pronta(item, fornecedor.apply(item)), pool)
                        .completeOnTimeout(new Parte.Falhou(item, "sem resposta em " + limiteMs + " ms"), limiteMs, TimeUnit.MILLISECONDS)
                        .exceptionally(e -> new Parte.Falhou(item, e.getCause() != null ? e.getCause().getMessage() : e.getMessage())))
                .toList();
        List<Parte> partes = futuros.stream().map(CompletableFuture::join).toList();
        return new Resposta(partes, partes.stream().allMatch(p -> p instanceof Parte.Pronta));
    }
    // </region>
}
