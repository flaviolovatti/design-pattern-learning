package designpatterns.structural.composite.modern;

import java.util.List;
import java.util.stream.Stream;

/**
 * MODERNO: a árvore como dados selados e as operações como funções recursivas com {@code switch}.
 *
 * <p>No {@code after}, cada operação nova (impostos, frete) é um método novo na interface e em todas as classes.
 * Aqui, as classes ficam fixas e cada operação é uma função a mais, fora delas. É o mesmo trade-off do Visitor:
 * fácil adicionar operações, difícil adicionar tipos de nó. Com {@code sealed}, um tipo novo de nó
 * quebra a compilação em cada {@code switch}, então "difícil" vira "o compilador lista onde mexer".
 */
public sealed interface Item {

    record Sku(String name, long cents, double kg, String ncm) implements Item { }

    record Bundle(String name, double discount, List<Item> children) implements Item {
        public Bundle {
            children = List.copyOf(children);    // imutável: ciclos são impossíveis por construção
        }
    }

    static long cents(Item item) {
        return switch (item) {
            case Sku s -> s.cents();
            case Bundle b -> Math.round(b.children().stream().mapToLong(Item::cents).sum() * (1 - b.discount()));
        };
    }

    /** Achata a árvore em folhas: o que a expedição precisa separar, item a item. */
    static Stream<Sku> leaves(Item item) {
        return switch (item) {
            case Sku s -> Stream.of(s);
            case Bundle b -> b.children().stream().flatMap(Item::leaves);
        };
    }

    /** Uma operação nova sem tocar nos records: imposto por NCM sobre o preço de cada folha. */
    static long taxCents(Item item) {
        return leaves(item).mapToLong(s -> Math.round(s.cents() * (s.ncm().startsWith("8471") ? 0.15 : 0.10))).sum();
    }

    static int depth(Item item) {
        return switch (item) {
            case Sku s -> 1;
            case Bundle b -> 1 + b.children().stream().mapToInt(Item::depth).max().orElse(0);
        };
    }
}
