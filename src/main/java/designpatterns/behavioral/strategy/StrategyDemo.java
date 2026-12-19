package designpatterns.behavioral.strategy;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.strategy.after.Carrier;
import designpatterns.behavioral.strategy.after.Checkout;
import designpatterns.behavioral.strategy.after.Motoboy;
import designpatterns.behavioral.strategy.after.Pac;
import designpatterns.behavioral.strategy.after.Pickup;
import designpatterns.behavioral.strategy.after.Sedex;
import designpatterns.behavioral.strategy.after.ShippingStrategy;
import designpatterns.behavioral.strategy.before.ShippingCalculator;
import designpatterns.behavioral.strategy.modern.Shipping;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Strategy com cálculo de frete em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/01-strategy.html.
 */
public class StrategyDemo {

    static final Parcel SMALL_NEARBY = new Parcel(1.2, 8, 8_990);     // fone de ouvido, 8 km
    static final Parcel HEAVY_FAR = new Parcel(24, 1_150, 189_900);   // geladeira, 1.150 km

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_choicePolicy();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: um switch por pergunta");
        ShippingCalculator calc = new ShippingCalculator();
        say("Pacote pequeno, perto: %s", SMALL_NEARBY);
        for (String m : List.of("PAC", "SEDEX", "MOTOBOY", "RETIRADA")) {
            say("  %-15s %12s  %d dia(s)", m, brl(calc.cost(m, SMALL_NEARBY)), calc.days(m, SMALL_NEARBY));
        }

        section("Chega o requisito: transportadora para cargas pesadas");
        say("O dev adiciona o case em cost()... e esquece o de days().");
        say("Pacote pesado, longe: %s", HEAVY_FAR);
        say("  custo:  %s  (compilou e funciona)", brl(calc.cost("TRANSPORTADORA", HEAVY_FAR)));
        try {
            calc.days("TRANSPORTADORA", HEAVY_FAR);
        } catch (IllegalArgumentException e) {
            say("  prazo:  💥 %s", e.getMessage());
            say("  O compilador não tinha como avisar: o switch aceita qualquer String.");
        }

        section("E a elegibilidade fica no meio do cálculo");
        try {
            calc.cost("MOTOBOY", HEAVY_FAR);
        } catch (IllegalArgumentException e) {
            say("  Para saber se o motoboy atende, a tela precisa chamar cost() e capturar exceção: %s", e.getMessage());
        }
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: uma classe por modalidade, o Checkout não muda");
        List<ShippingStrategy> strategies = List.of(new Pac(), new Sedex(), new Motoboy(), new Pickup());
        Checkout checkout = new Checkout(strategies);
        printQuotes("Pacote pequeno, perto", checkout, SMALL_NEARBY);
        printQuotes("Pacote pesado, longe (motoboy some sozinho: supports() = false)", checkout, HEAVY_FAR);

        section("Requisito novo: transportadora = 1 arquivo novo (Carrier.java)");
        Checkout withCarrier = new Checkout(List.of(new Pac(), new Sedex(), new Motoboy(), new Pickup(), new Carrier()));
        printQuotes("Pacote pesado, longe", withCarrier, HEAVY_FAR);
        say("Arquivos alterados: 0. Arquivos novos: 1. Esquecer days() não compila.");

        section("Estratégia com configuração: SEDEX com 30% de desconto de contrato");
        Checkout b2b = new Checkout(List.of(new Pac(), new Sedex(0.30), new Carrier()));
        printQuotes("Cliente B2B, pacote pesado", b2b, HEAVY_FAR);
    }

    static void scenario3_choicePolicy() {
        title("Cenário 3 — A política de escolha também é uma estratégia (Comparator)");
        say("Só entrega em casa (sem retirada), para a escolha ficar interessante.");
        Checkout checkout = new Checkout(List.of(new Pac(), new Sedex(), new Motoboy(), new Carrier()));
        for (Parcel p : List.of(SMALL_NEARBY, HEAVY_FAR)) {
            say("%s", p);
            say("  mais barato:      %s", fmt(checkout.best(p, Checkout.CHEAPEST).orElseThrow()));
            say("  mais rápido:      %s", fmt(checkout.best(p, Checkout.FASTEST).orElseThrow()));
            say("  custo-benefício:  %s   (cada dia de espera custa R$ 5,00)", fmt(checkout.best(p, Checkout.BEST_VALUE).orElseThrow()));
        }
        say("Três políticas, zero ifs: o Checkout recebe um Comparator e não sabe qual é.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: estratégia como função (record + lambdas)");
        List<Shipping> options = new java.util.ArrayList<>(Shipping.DEFAULTS);
        options.replaceAll(s -> s.id().equals("PAC") ? s.freeAbove(10_000) : s);   // PAC grátis a partir de R$ 100
        for (Parcel p : List.of(SMALL_NEARBY, HEAVY_FAR)) {
            say("%s", p);
            options.stream()
                    .filter(s -> s.supports().test(p))
                    .forEach(s -> say("  %-22s %12s  %d dia(s)", s.id(), brl(s.cost().applyAsLong(p)), s.days().applyAsInt(p)));
        }
        say("Bom para regras curtas e montadas por configuração.");
        say("Ruim quando a estratégia cresce: lambda não tem nome no stack trace nem lugar óbvio para teste.");
    }

    private static String fmt(Checkout.Quote q) {
        return String.format("%-15s %10s em %d dia(s)", q.method(), brl(q.cents()), q.days());
    }

    private static void printQuotes(String label, Checkout checkout, Parcel p) {
        say("%s: %s", label, p);
        for (Checkout.Quote q : checkout.quotes(p)) {
            say("  %-17s %12s  %d dia(s)", q.method(), brl(q.cents()), q.days());
        }
    }
}
