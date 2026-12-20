package designpatterns.behavioral.interpreter;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.interpreter.Promotions.Rule;
import designpatterns.behavioral.interpreter.after.Promotion;
import designpatterns.behavioral.interpreter.before.PromotionEngine;
import designpatterns.behavioral.interpreter.modern.Rules;
import designpatterns.behavioral.interpreter.modern.Rules.Expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Demo do Interpreter com as regras de promoção do painel de marketing, em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/23-interpreter.html.
 */
public class InterpreterDemo {

    static final String ATACADO_CORRIGIDA = "itens >= 3 e subtotal >= 300";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_grammar();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: a regra é avaliada direto do texto, a cada checkout");
        PromotionEngine engine = new PromotionEngine();
        header();
        for (Rule rule : Promotions.ALL) {
            Promotion expected = Promotion.define(rule.name(), rule == Promotions.ATACADO ? ATACADO_CORRIGIDA : rule.source());
            List<String> cells = new ArrayList<>();
            for (Cart c : Customers.ALL) {
                boolean got = engine.applies(rule, c);
                boolean want = expected.appliesTo(c);
                cells.add((got ? "sim" : "não") + (got != want ? " 💥" : ""));
            }
            row(rule.name(), cells);
        }
        section("O que deu errado");
        say("💥 Boas-vindas: \"vip ou primeira_compra e subtotal >= 200\" foi lida da esquerda para a direita,");
        say("   como (vip ou primeira_compra) e subtotal >= 200. A Ana é VIP com R$ 150 e ficou sem.");
        say("💥 Games: o avaliador não conhece \"não\" nem parênteses. Estourou para todos, e a promoção sumiu.");
        say("💥 Leve 3+: \"3OO\" (letra O) foi salvo sem reclamar e estoura em cada checkout.");
        say("O log, que ninguém lê, tem %d entradas:", engine.log().size());
        engine.log().stream().distinct().limit(3).forEach(l -> say("    %s", l));
        say("    ...");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: Interpreter, a regra vira uma árvore de objetos");
        section("Salvar a promoção = analisar a regra");
        List<Promotion> saved = new ArrayList<>();
        for (Rule rule : Promotions.ALL) {
            try {
                Promotion p = Promotion.define(rule.name(), rule.source());
                saved.add(p);
                say("✓ %-20s %s", rule.name(), p.condition());
            } catch (RuleSyntaxException e) {
                say("✗ %-20s não salva: %s", rule.name(), e.getMessage());
                for (String line : e.pointer(rule.source()).split("\n")) {
                    say("      %s", line);
                }
            }
        }
        say("Os parênteses no toString mostram como a regra foi entendida: \"e\" liga mais forte que \"ou\".");
        say("O marketing corrige para \"%s\" e salva.", ATACADO_CORRIGIDA);
        saved.add(Promotion.define(Promotions.ATACADO.name(), ATACADO_CORRIGIDA));

        section("Checkout");
        header();
        for (Promotion p : saved) {
            row(p.name(), Customers.ALL.stream().map(c -> p.appliesTo(c) ? "sim" : "não").toList());
        }
        say("Cada nó sabe se interpretar: Or chama left e right, Compare lê o campo do carrinho.");
        say("Nenhuma promoção salva lança exceção no checkout: o parser já recusou o que não fazia sentido.");
    }

    static void scenario3_grammar() {
        title("Cenário 3 — A gramática cresce: uma classe nova por regra");
        section("Operador novo: em");
        String games2 = "categorias contém \"games\" e não uf em (\"AM\", \"RR\", \"AC\")";
        Promotion p = Promotion.define("Games fora do Norte", games2);
        say("%s", games2);
        say("  → %s", p.condition());
        say("  %s", String.join(" · ", Customers.ALL.stream().map(c -> c.customer() + ": " + yn(p.appliesTo(c))).toList()));
        say("Custo: o record In (interpret + toString) e um ramo em RuleParser.primary(). Nenhum outro nó mudou.");

        section("Erros que o parser pega na hora de salvar");
        for (String bad : List.of("uf >= \"SP\"", "subtotal > \"300\"", "categoria contém \"games\"",
                "vip e (subtotal > 100", "subtotal >= 1.299,90 ou")) {
            try {
                Promotion.define("teste", bad);
                say("✓ %s", bad);
            } catch (RuleSyntaxException e) {
                say("✗ %-28s %s", bad, e.getMessage());
            }
        }

        section("Até onde vai");
        say("Uma classe por regra da gramática é ótimo para uma linguagem pequena como esta.");
        say("Com datas, funções, aritmética e dez níveis de precedência, o número de classes explode:");
        say("aí entra um gerador de parser (ANTLR) ou uma linguagem pronta (SpEL, CEL, JSON Logic).");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: a árvore como dado, as operações como funções");
        Expr boasVindas = Rules.parse(Promotions.BOAS_VINDAS.source());
        Expr games = Rules.parse(Promotions.GAMES.source());

        section("Operação 1 e 2: avaliar e mostrar");
        say("%s", Rules.show(boasVindas));
        say("  %s", String.join(" · ", Customers.ALL.stream().map(c -> c.customer() + ": " + yn(Rules.eval(boasVindas, c))).toList()));

        section("Operação 3: explicar ao atendimento por que a Ana ganhou");
        Rules.explain(boasVindas, Customers.ANA).forEach(l -> say("  %s", l));
        section("... e por que a Carla não ganhou o de games");
        Rules.explain(games, Customers.CARLA).forEach(l -> say("  %s", l));

        section("Operação 4: quais campos a regra lê");
        say("games lê %s: se o checkout parar de mandar a UF, o painel sabe quais promoções quebram.",
                Rules.fields(games).stream().map(Field::word).toList());

        section("Operação 5: compilar para Predicate<Cart>");
        Predicate<Cart> compiled = Rules.compile(games);
        say("Customers.ALL.stream().filter(compiled) → %s",
                Customers.ALL.stream().filter(compiled).map(Cart::customer).toList());
        say("A árvore é percorrida uma vez, na compilação; depois são só lambdas encadeadas.");
        say("Cinco operações sobre os mesmos records, cada uma com um switch exaustivo: é o Visitor do 22.");
        say("Com Interpreter clássico, cada operação nova seria um método novo em cada uma das 7 classes de nó do after.");
    }

    private static String yn(boolean b) {
        return b ? "sim" : "não";
    }

    private static void header() {
        say("%-22s %-10s %-10s %-10s %s", "promoção", "Ana", "Bruno", "Carla", "Diego");
    }

    private static void row(String name, List<String> cells) {
        StringBuilder sb = new StringBuilder(String.format("%-22s", name));
        cells.forEach(c -> sb.append(String.format(" %-10s", c)));
        say("%s", sb.toString().stripTrailing());
    }
}
