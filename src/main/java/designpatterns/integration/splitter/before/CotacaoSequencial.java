package designpatterns.integration.splitter.before;

import designpatterns.integration.splitter.Itens;
import designpatterns.integration.splitter.Itens.Item;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Um laço cota item por item: o mais lento atrasa tudo, e a falha de um derruba o pedido inteiro. */
public final class CotacaoSequencial {

    private CotacaoSequencial() {
    }

    // <region before>
    public static int prazoDoPedido(List<Item> itens, Function<Item, Integer> fornecedor) {
        int maior = 0;
        for (Item item : itens) {
            int prazo = fornecedor.apply(item);               // bloqueia; uma exceção aborta o laço
            maior = Math.max(maior, prazo);
        }
        return maior;
    }
    // </region>

    public static Map<String, Integer> fornecedoresFake() {
        return Map.of("caneta", 2, "caderno", 3, "mochila", 7, "lapis", 2);
    }

    public static Item item(String sku) {
        return Itens.PEDIDO.itens().stream().filter(i -> i.sku().equals(sku)).findFirst().orElseThrow();
    }
}
