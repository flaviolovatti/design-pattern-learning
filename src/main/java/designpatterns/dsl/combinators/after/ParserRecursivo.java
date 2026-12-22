package designpatterns.dsl.combinators.after;

import designpatterns.dsl.combinators.Ast;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Descida recursiva escrita à mão: uma função por regra da gramática. É a forma clássica de parser de DSL, a mesma
 * do RuleParser do exemplo 23 (Interpreter). Aqui ela existe para comparar, na mesma gramática, com os combinadores.
 */
public final class ParserRecursivo {

    private static final Pattern TOKEN = Pattern.compile("\\s*(\\(|\\)|[<>=]|[A-Za-z_][A-Za-z0-9_]*|\\d+)");

    // <region after>
    private final List<String> tokens = new ArrayList<>();
    private int i = 0;

    public ParserRecursivo(String texto) {
        Matcher m = TOKEN.matcher(texto);
        int fim = 0;
        while (m.find() && m.start() == fim) {
            tokens.add(m.group(1));
            fim = m.end();
        }
        if (fim != texto.stripTrailing().length()) throw new IllegalArgumentException("caractere inesperado na posição " + fim);
    }

    public static Ast analisar(String texto) {
        var p = new ParserRecursivo(texto);
        Ast a = p.expr();
        if (p.i < p.tokens.size()) throw new IllegalArgumentException("sobrou \"" + p.tokens.get(p.i) + "\" no token " + (p.i + 1));
        return a;
    }

    private Ast expr() {                                   // expr := term ("or" term)*
        Ast a = term();
        while (tem("or")) {
            i++;
            a = new Ast.Ou(a, term());
        }
        return a;
    }

    private Ast term() {                                   // term := factor ("and" factor)*
        Ast a = factor();
        while (tem("and")) {
            i++;
            a = new Ast.E(a, factor());
        }
        return a;
    }

    private Ast factor() {                                 // factor := "(" expr ")" | comparação
        if (tem("(")) {
            i++;
            Ast a = expr();
            esperar(")");
            return a;
        }
        String campo = proximo("um nome de campo");
        String op = proximo("um operador");
        if (!op.matches("[<>=]")) throw new IllegalArgumentException("esperava um operador (<, > ou =) mas veio \"" + op + "\" no token " + i);
        String valor = proximo("um valor");
        Object v = valor.chars().allMatch(Character::isDigit) ? (Object) Long.parseLong(valor) : valor;
        return new Ast.Cmp(campo, op, v);
    }

    private boolean tem(String t) {
        return i < tokens.size() && tokens.get(i).equals(t);
    }

    private void esperar(String t) {
        if (!tem(t)) throw new IllegalArgumentException("esperava \"" + t + "\" no token " + (i + 1));
        i++;
    }

    private String proximo(String o) {
        if (i >= tokens.size()) throw new IllegalArgumentException("esperava " + o + " mas o texto acabou");
        return tokens.get(i++);
    }
    // </region>
}
