package designpatterns.behavioral.interpreter.modern;

import designpatterns.behavioral.interpreter.Cart;
import designpatterns.behavioral.interpreter.Field;
import designpatterns.behavioral.interpreter.Lexer;
import designpatterns.behavioral.interpreter.Lexer.Kind;
import designpatterns.behavioral.interpreter.Lexer.Token;
import designpatterns.behavioral.interpreter.Op;
import designpatterns.behavioral.interpreter.RuleSyntaxException;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Moderno: a árvore é dado (records selados, sem método nenhum) e cada operação é uma função
 * com switch exaustivo. Avaliar é só uma delas; explicar, listar campos e compilar para Predicate
 * são outras, sem tocar nos nós. É o Interpreter encontrando o Visitor do 22.
 */
public final class Rules {

    private Rules() {
    }

    public sealed interface Expr { }

    public record Or(Expr left, Expr right) implements Expr { }

    public record And(Expr left, Expr right) implements Expr { }

    public record Not(Expr inner) implements Expr { }

    public record Flag(Field field) implements Expr { }

    public record NumCmp(Field field, Op op, double value) implements Expr { }

    public record TextCmp(Field field, Op op, String value) implements Expr { }

    public record Contains(Field field, String text) implements Expr { }

    public record In(Field field, List<String> options) implements Expr { }

    // ---------- operação 1: avaliar ----------

    public static boolean eval(Expr e, Cart cart) {
        return switch (e) {
            case Or(var l, var r) -> eval(l, cart) || eval(r, cart);
            case And(var l, var r) -> eval(l, cart) && eval(r, cart);
            case Not(var inner) -> !eval(inner, cart);
            case Flag(var f) -> (Boolean) f.read(cart);
            case NumCmp(var f, var op, var v) -> op.test((Double) f.read(cart), v);
            case TextCmp(var f, var op, var v) -> op.test((String) f.read(cart), v);
            case Contains(var f, var text) -> ((Set<?>) f.read(cart)).contains(text);
            case In(var f, var options) -> options.contains((String) f.read(cart));
        };
    }

    // ---------- operação 2: mostrar como foi entendida ----------

    public static String show(Expr e) {
        return switch (e) {
            case Or(var l, var r) -> "(" + show(l) + " ou " + show(r) + ")";
            case And(var l, var r) -> "(" + show(l) + " e " + show(r) + ")";
            case Not(var inner) -> "não " + show(inner);
            case Flag(var f) -> f.word();
            case NumCmp(var f, var op, var v) -> f.word() + " " + op.symbol() + " " + Lexer.format(v);
            case TextCmp(var f, var op, var v) -> f.word() + " " + op.symbol() + " \"" + v + "\"";
            case Contains(var f, var text) -> f.word() + " contém \"" + text + "\"";
            case In(var f, var options) -> f.word() + " em " + options;
        };
    }

    // ---------- operação 3: explicar por que deu (ou não deu) ----------

    public static List<String> explain(Expr e, Cart cart) {
        List<String> lines = new ArrayList<>();
        explain(e, cart, 0, lines);
        return lines;
    }

    private static void explain(Expr e, Cart cart, int depth, List<String> out) {
        String mark = (eval(e, cart) ? "✓ " : "✗ ");
        String pad = "  ".repeat(depth);
        switch (e) {
            case Or(var l, var r) -> {
                out.add(pad + mark + "ou");
                explain(l, cart, depth + 1, out);
                explain(r, cart, depth + 1, out);
            }
            case And(var l, var r) -> {
                out.add(pad + mark + "e");
                explain(l, cart, depth + 1, out);
                explain(r, cart, depth + 1, out);
            }
            case Not(var inner) -> {
                out.add(pad + mark + "não");
                explain(inner, cart, depth + 1, out);
            }
            case Flag f -> out.add(pad + mark + show(f));
            case NumCmp(var f, var op, var v) -> out.add(pad + mark + show(e) + "   (" + f.word() + " = "
                    + Lexer.format((Double) f.read(cart)) + ")");
            case TextCmp(var f, var op, var v) -> out.add(pad + mark + show(e) + "   (" + f.word() + " = \"" + f.read(cart) + "\")");
            case Contains(var f, var text) -> out.add(pad + mark + show(e) + "   (" + new TreeSet<Object>((Set<?>) f.read(cart)) + ")");
            case In(var f, var options) -> out.add(pad + mark + show(e) + "   (" + f.word() + " = \"" + f.read(cart) + "\")");
        }
    }

    // ---------- operação 4: quais campos a regra lê ----------

    public static Set<Field> fields(Expr e) {
        return switch (e) {
            case Or(var l, var r) -> union(fields(l), fields(r));
            case And(var l, var r) -> union(fields(l), fields(r));
            case Not(var inner) -> fields(inner);
            case Flag(var f) -> EnumSet.of(f);
            case NumCmp(var f, var op, var v) -> EnumSet.of(f);
            case TextCmp(var f, var op, var v) -> EnumSet.of(f);
            case Contains(var f, var text) -> EnumSet.of(f);
            case In(var f, var options) -> EnumSet.of(f);
        };
    }

    private static Set<Field> union(Set<Field> a, Set<Field> b) {
        EnumSet<Field> s = EnumSet.noneOf(Field.class);
        s.addAll(a);
        s.addAll(b);
        return s;
    }

    // ---------- operação 5: compilar para um Predicate (a árvore é percorrida uma vez) ----------

    public static Predicate<Cart> compile(Expr e) {
        return switch (e) {
            case Or(var l, var r) -> compile(l).or(compile(r));
            case And(var l, var r) -> compile(l).and(compile(r));
            case Not(var inner) -> compile(inner).negate();
            case Flag(var f) -> c -> (Boolean) f.read(c);
            case NumCmp(var f, var op, var v) -> c -> op.test((Double) f.read(c), v);
            case TextCmp(var f, var op, var v) -> c -> op.test((String) f.read(c), v);
            case Contains(var f, var text) -> c -> ((Set<?>) f.read(c)).contains(text);
            case In(var f, var options) -> c -> options.contains((String) f.read(c));
        };
    }

    // ---------- o parser: a mesma gramática do after, produzindo records ----------

    public static Expr parse(String source) {
        return new Parser(Lexer.tokenize(source)).rule();
    }

    private static final class Parser {
        private final List<Token> tokens;
        private int pos;

        Parser(List<Token> tokens) {
            this.tokens = tokens;
        }

        Expr rule() {
            Expr e = or();
            expect(Kind.END, "fim da regra");
            return e;
        }

        Expr or() {
            Expr left = and();
            while (peek().isWord("ou")) {
                next();
                left = new Or(left, and());
            }
            return left;
        }

        Expr and() {
            Expr left = not();
            while (peek().isWord("e")) {
                next();
                left = new And(left, not());
            }
            return left;
        }

        Expr not() {
            if (peek().isWord("não")) {
                next();
                return new Not(not());
            }
            return primary();
        }

        Expr primary() {
            Token t = next();
            if (t.kind() == Kind.LPAREN) {
                Expr inner = or();
                expect(Kind.RPAREN, "')'");
                return inner;
            }
            Field f = t.kind() == Kind.WORD ? Field.byWord(t.text()).orElse(null) : null;
            if (f == null) {
                throw new RuleSyntaxException("campo desconhecido '" + t.text() + "' (campos: " + Field.words() + ")", t.column());
            }
            if (f.type() == Field.Type.BOOL) {
                return new Flag(f);
            }
            Token op = next();
            return switch (f.type()) {
                case SET -> {
                    check(op.isWord("contém"), op, f.word() + " é uma lista: use contém");
                    yield new Contains(f, expect(Kind.STRING, "um texto entre aspas").text());
                }
                case TEXT -> {
                    if (op.isWord("em")) {
                        expect(Kind.LPAREN, "'('");
                        List<String> options = new ArrayList<>();
                        options.add(expect(Kind.STRING, "um texto entre aspas").text());
                        while (peek().kind() == Kind.COMMA) {
                            next();
                            options.add(expect(Kind.STRING, "um texto entre aspas").text());
                        }
                        expect(Kind.RPAREN, "')'");
                        yield new In(f, List.copyOf(options));
                    }
                    check(op.text().equals("=") || op.text().equals("!="), op, f.word() + " é texto: só aceita =, != e em");
                    yield new TextCmp(f, Op.of(op.text()), expect(Kind.STRING, "um texto entre aspas").text());
                }
                case NUMBER -> {
                    check(op.kind() == Kind.OP, op, "esperava um operador depois de '" + f.word() + "', encontrei '" + op.text() + "'");
                    Token lit = next();
                    check(lit.isNumber(), lit, f.word() + " é número: esperava um número, encontrei '" + lit.text() + "'");
                    yield new NumCmp(f, Op.of(op.text()), Lexer.number(lit));
                }
                case BOOL -> throw new IllegalStateException();
            };
        }

        private void check(boolean ok, Token at, String message) {
            if (!ok) {
                throw new RuleSyntaxException(message, at.column());
            }
        }

        private Token expect(Kind kind, String what) {
            Token t = next();
            check(t.kind() == kind, t, "esperava " + what + ", encontrei '" + t.text() + "'");
            return t;
        }

        private Token peek() {
            return tokens.get(pos);
        }

        private Token next() {
            Token t = tokens.get(pos);
            if (t.kind() != Kind.END) {
                pos++;
            }
            return t;
        }
    }
}
