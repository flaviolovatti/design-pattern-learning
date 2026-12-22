package designpatterns.dsl.combinators;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.dsl.combinators.after.ParserRecursivo;
import designpatterns.dsl.combinators.before.FiltroPorString;
import designpatterns.dsl.combinators.modern.Combinadores;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo de parser (descida recursiva e combinadores) para filtros de pedidos, em 4 cenários.
 * A descida recursiva é a mesma técnica do RuleParser do exemplo 23 (Interpreter); aqui ela serve de base de
 * comparação para os combinadores. Acompanhe a saída junto com docs/dsl/52-parser-combinators.html.
 */
public class CombinatorsDemo {

    static final List<String> ERRADOS = List.of("valor 100", "(valor > 100", "valor > 100 pais = BR");

    static List<String> ids(java.util.function.Predicate<Map<String, Object>> f) {
        return Ast.PEDIDOS.stream().filter(f).map(p -> (String) p.get("id")).toList();
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_recursiveDescent();
        scenario3_combinators();
        scenario4_extend();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: split de texto, sem parênteses");
        String simples = "valor > 100 and pais = BR";
        say("\"%s\" → %s", simples, ids(p -> FiltroPorString.aceita(simples, p)));
        String comParenteses = "valor > 100 and (pais = BR or tipo = FISICO)";
        say("\"%s\" → %s   ← sem erro nenhum, e a resposta certa seria [p1, p2]", comParenteses, ids(p -> FiltroPorString.aceita(comParenteses, p)));
        say("sem parênteses, o único jeito de escrever a regra é duplicar o que está dentro deles.");
    }

    static void scenario2_recursiveDescent() {
        title("Cenário 2 — A base: a descida recursiva do Interpreter (23), na gramática deste filtro");
        say("é o desenho do RuleParser do 23: uma função por regra, do que liga mais fraco (or) ao mais forte (parênteses).");
        for (String f : List.of("valor > 100 and (pais = BR or tipo = FISICO)", "valor > 100 and pais = BR or tipo = FISICO")) {
            Ast ast = ParserRecursivo.analisar(f);
            say("\"%s\" → %s", f, ids(p -> Ast.avaliar(ast, p)));
        }
        say("a segunda não tem parênteses: \"and\" liga antes de \"or\", então é (valor > 100 e BR) ou FISICO.");
        for (String ruim : ERRADOS) {
            try {
                ParserRecursivo.analisar(ruim);
            } catch (IllegalArgumentException e) {
                say("\"%s\" → %s", ruim, e.getMessage());
            }
        }
    }

    static void scenario3_combinators() {
        title("Cenário 3 — Java moderno: combinadores, a gramática é a própria definição");
        String f = "valor > 100 and (pais = BR or tipo = FISICO)";
        Ast ast = Combinadores.analisar(f, false);
        say("\"%s\" → %s", f, ids(p -> Ast.avaliar(ast, p)));
        say("árvore: %s", ast);
        say("os mesmos textos errados do cenário 2, nos dois parsers:");
        for (String ruim : ERRADOS) {
            say("  \"%s\"", ruim);
            say("    à mão:        %s", erro(() -> ParserRecursivo.analisar(ruim)));
            say("    combinadores: %s", erro(() -> Combinadores.analisar(ruim, false)));
        }
        say("o combinador simples só sabe que não casou. A mensagem boa da descida recursiva tem de ser construída à parte.");
    }

    static String erro(Runnable analisar) {
        try {
            analisar.run();
            return "aceito";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    static void scenario4_extend() {
        title("Cenário 4 — Estender a linguagem: acrescentar \"not\" é uma linha na gramática");
        String f = "not pais = BR and valor > 100";
        try {
            Combinadores.analisar(f, false);
        } catch (IllegalArgumentException e) {
            say("sem a extensão: %s", e.getMessage());
        }
        Ast ast = Combinadores.analisar(f, true);
        say("com a extensão: \"%s\" → %s", f, ids(p -> Ast.avaliar(ast, p)));
        say("árvore: %s", ast);
        say("no RuleParser do 23, o \"não\" também é um método curto. O ganho dos combinadores não é tamanho:");
        say("é a gramática virar um valor que se monta, se combina e se estende em tempo de execução.");
    }
}
