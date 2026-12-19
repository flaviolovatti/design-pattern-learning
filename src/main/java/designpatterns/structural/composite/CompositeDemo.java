package designpatterns.structural.composite;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.structural.composite.after.Bundle;
import designpatterns.structural.composite.after.CartItem;
import designpatterns.structural.composite.after.Product;
import designpatterns.structural.composite.before.Cart;
import designpatterns.structural.composite.modern.Item;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Composite com kits de produtos em 4 cenários.
 * Acompanhe a saída junto com docs/structural/13-composite.html.
 */
public class CompositeDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_cycles();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: instanceof em cada nível da árvore");
        Cart cart = new Cart();
        Cart.Kit perifericos = new Cart.Kit("Kit Periféricos", 0.10);
        perifericos.contents.add(new Cart.Product("Teclado", 24_990, 0.9));
        perifericos.contents.add(new Cart.Product("Mouse", 12_990, 0.2));
        Cart.Kit homeOffice = new Cart.Kit("Kit Home Office", 0.05);
        homeOffice.contents.add(new Cart.Product("Monitor 27\"", 149_990, 6.5));
        homeOffice.contents.add(perifericos);                  // kit dentro de kit
        cart.lines.add(homeOffice);
        cart.lines.add(new Cart.Product("Cabo HDMI", 3_990, 0.1));
        say("Carrinho: Kit Home Office (Monitor + Kit Periféricos) + Cabo HDMI");
        say("Total calculado: %s   Peso: %.1f kg", brl(cart.totalCents()), cart.totalKg());
        long expected = Math.round((149_990 + Math.round((24_990 + 12_990) * 0.90)) * 0.95) + 3_990;
        say("Total correto:   %s   Peso: 7,7 kg", brl(expected));
        say("💥 Teclado e mouse saíram de graça: o terceiro nível não estava no instanceof.");
    }

    static CartItem sampleCart() {
        Bundle perifericos = new Bundle("Kit Periféricos", 0.10)
                .add(new Product("Teclado", 24_990, 0.9))
                .add(new Product("Mouse", 12_990, 0.2));
        Bundle homeOffice = new Bundle("Kit Home Office", 0.05)
                .add(new Product("Monitor 27\"", 149_990, 6.5))
                .add(perifericos);
        return new Bundle("Carrinho", 0)
                .add(homeOffice)
                .add(new Product("Cabo HDMI", 3_990, 0.1));
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: produto e kit respondem às mesmas perguntas");
        CartItem cart = sampleCart();
        StringBuilder sb = new StringBuilder();
        cart.render(sb, "  ");
        System.out.print(sb);
        say("Total: %s   Peso: %.1f kg   Unidades: %d", brl(cart.cents()), cart.kg(), cart.units());

        section("Uniformidade: o mesmo código para uma folha e para uma árvore");
        for (CartItem i : List.of(new Product("Cabo HDMI", 3_990, 0.1), ((Bundle) cart).children().getFirst(), cart)) {
            say("  %-18s %12s  %4.1f kg  %d un.", i.name(), brl(i.cents()), i.kg(), i.units());
        }
        say("Kit dentro de kit dentro de kit: nenhuma linha a mais. A recursão cobre qualquer profundidade.");
    }

    static void scenario3_cycles() {
        title("Cenário 3 — O que o composto precisa proteger: ciclos");
        Bundle a = new Bundle("Kit A", 0);
        Bundle b = new Bundle("Kit B", 0).add(a);
        try {
            a.add(b);
        } catch (IllegalArgumentException e) {
            say("Kit A.add(Kit B), sendo que B já contém A: ✗ %s", e.getMessage());
            say("Sem essa checagem, cents() entraria em recursão infinita: StackOverflowError no checkout.");
        }
        try {
            a.add(a);
        } catch (IllegalArgumentException e) {
            say("Kit A.add(Kit A): ✗ %s", e.getMessage());
        }
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: árvore selada e operações como funções");
        Item cart = new Item.Bundle("Carrinho", 0, List.of(
                new Item.Bundle("Kit Home Office", 0.05, List.of(
                        new Item.Sku("Monitor 27\"", 149_990, 6.5, "8528"),
                        new Item.Bundle("Kit Periféricos", 0.10, List.of(
                                new Item.Sku("Teclado", 24_990, 0.9, "8471"),
                                new Item.Sku("Mouse", 12_990, 0.2, "8471"))))),
                new Item.Sku("Cabo HDMI", 3_990, 0.1, "8544")));
        say("Total:        %s (igual ao do cenário 2)", brl(Item.cents(cart)));
        say("Profundidade: %d níveis", Item.depth(cart));
        say("Folhas para a expedição: %s", Item.leaves(cart).map(Item.Sku::name).toList());
        say("Imposto (operação nova, nenhum record alterado): %s", brl(Item.taxCents(cart)));
        say("Records imutáveis: um kit só recebe filhos já prontos, então um ciclo não tem como ser montado.");
    }
}
