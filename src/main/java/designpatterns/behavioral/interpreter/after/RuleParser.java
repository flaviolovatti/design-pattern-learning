package designpatterns.behavioral.interpreter.after;

import designpatterns.behavioral.interpreter.Field;
import designpatterns.behavioral.interpreter.Lexer;
import designpatterns.behavioral.interpreter.Lexer.Kind;
import designpatterns.behavioral.interpreter.Lexer.Token;
import designpatterns.behavioral.interpreter.Op;
import designpatterns.behavioral.interpreter.RuleSyntaxException;
import designpatterns.behavioral.interpreter.after.Conditions.And;
import designpatterns.behavioral.interpreter.after.Conditions.Compare;
import designpatterns.behavioral.interpreter.after.Conditions.Contains;
import designpatterns.behavioral.interpreter.after.Conditions.Flag;
import designpatterns.behavioral.interpreter.after.Conditions.In;
import designpatterns.behavioral.interpreter.after.Conditions.Not;
import designpatterns.behavioral.interpreter.after.Conditions.Or;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser descendente recursivo: um método por regra da gramática, do que liga mais fraco ao mais forte.
 *
 * <pre>
 *   regra     := ou
 *   ou        := e ("ou" e)*
 *   e         := nao ("e" nao)*
 *   nao       := "não" nao | primario
 *   primario  := "(" ou ")" | campo-booleano | campo op literal
 *              | campo "contém" texto | campo "em" "(" texto ("," texto)* ")"
 * </pre>
 *
 * O GoF não fala de parsing, mas é ele que transforma o texto na árvore, e que valida campos e tipos
 * quando a regra é salva, e não no checkout.
 */
public final class RuleParser {

    private final List<Token> tokens;
    private int pos;

    private RuleParser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public static Condition parse(String source) {
        RuleParser p = new RuleParser(Lexer.tokenize(source));
        Condition c = p.or();
        p.expect(Kind.END, "fim da regra");
        return c;
    }

    private Condition or() {
        Condition left = and();
        while (peek().isWord("ou")) {
            next();
            left = new Or(left, and());
        }
        return left;
    }

    private Condition and() {
        Condition left = not();
        while (peek().isWord("e")) {
            next();
            left = new And(left, not());
        }
        return left;
    }

    private Condition not() {
        if (peek().isWord("não")) {
            next();
            return new Not(not());
        }
        return primary();
    }

    private Condition primary() {
        Token t = next();
        if (t.kind() == Kind.LPAREN) {
            Condition inner = or();
            expect(Kind.RPAREN, "')'");
            return inner;
        }
        if (t.kind() != Kind.WORD) {
            throw error(t, "esperava um campo ou '(', encontrei '" + t.text() + "'");
        }
        Field field = Field.byWord(t.text()).orElseThrow(() ->
                error(t, "campo desconhecido '" + t.text() + "' (campos: " + Field.words() + ")"));
        if (field.type() == Field.Type.BOOL) {
            return new Flag(field);
        }
        Token op = next();
        if (op.isWord("contém")) {
            require(field, Field.Type.SET, op);
            return new Contains(field, expect(Kind.STRING, "um texto entre aspas").text());
        }
        if (op.isWord("em")) {
            require(field, Field.Type.TEXT, op);
            expect(Kind.LPAREN, "'('");
            List<String> options = new ArrayList<>();
            options.add(expect(Kind.STRING, "um texto entre aspas").text());
            while (peek().kind() == Kind.COMMA) {
                next();
                options.add(expect(Kind.STRING, "um texto entre aspas").text());
            }
            expect(Kind.RPAREN, "')'");
            return new In(field, List.copyOf(options));
        }
        if (op.kind() != Kind.OP) {
            throw error(op, "esperava um operador depois de '" + field.word() + "', encontrei '" + op.text() + "'");
        }
        Token lit = next();
        return switch (field.type()) {
            case NUMBER -> {
                if (!lit.isNumber()) {
                    throw error(lit, field.word() + " é número: esperava um número, encontrei '" + lit.text() + "'");
                }
                yield new Compare(field, Op.of(op.text()), Lexer.number(lit));
            }
            case TEXT -> {
                if (!op.text().equals("=") && !op.text().equals("!=")) {
                    throw error(op, field.word() + " é texto: só aceita = e !=");
                }
                if (lit.kind() != Kind.STRING) {
                    throw error(lit, field.word() + " é texto: esperava um texto entre aspas");
                }
                yield new Compare(field, Op.of(op.text()), lit.text());
            }
            default -> throw error(op, field.word() + " é uma lista: use contém");
        };
    }

    private void require(Field field, Field.Type type, Token at) {
        if (field.type() != type) {
            throw error(at, "'" + at.text() + "' não se aplica a " + field.word());
        }
    }

    private Token expect(Kind kind, String what) {
        Token t = next();
        if (t.kind() != kind) {
            throw error(t, "esperava " + what + ", encontrei '" + t.text() + "'");
        }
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

    private static RuleSyntaxException error(Token t, String message) {
        return new RuleSyntaxException(message, t.column());
    }
}
