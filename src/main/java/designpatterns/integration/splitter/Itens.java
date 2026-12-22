package designpatterns.integration.splitter;

import java.util.List;

/** Dados do cenário: um pedido com itens que vêm de fornecedores diferentes. */
public final class Itens {

    public record Item(String sku, String fornecedor, int quantidade) { }

    public record Pedido(String id, List<Item> itens) { }

    /** A resposta de um fornecedor para um item: o prazo de entrega em dias. */
    public record Cotacao(String correlacao, String sku, int prazoDias) { }

    public static final Pedido PEDIDO = new Pedido("ped-9", List.of(
            new Item("caneta", "forn-a", 10), new Item("caderno", "forn-b", 5),
            new Item("mochila", "forn-c", 1), new Item("lapis", "forn-a", 20)));

    private Itens() {
    }
}
