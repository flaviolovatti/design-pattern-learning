package designpatterns.integration.splitter.after;

import designpatterns.integration.splitter.Itens.Item;
import designpatterns.integration.splitter.Itens.Pedido;

import java.util.List;

/** Splitter: uma mensagem composta vira várias, cada uma carregando o id de correlação do pedido de origem. */
public final class Splitter {

    private Splitter() {
    }

    public record Parte(String correlacao, int indice, int total, Item item) { }

    // <region after>
    public static List<Parte> dividir(Pedido pedido) {
        int n = pedido.itens().size();
        return java.util.stream.IntStream.range(0, n)
                .mapToObj(i -> new Parte(pedido.id(), i, n, pedido.itens().get(i)))
                .toList();
    }
    // </region>
}
