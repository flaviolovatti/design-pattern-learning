package designpatterns.behavioral.interpreter.after;

import designpatterns.behavioral.interpreter.Cart;
import designpatterns.behavioral.interpreter.Field;
import designpatterns.behavioral.interpreter.Lexer;
import designpatterns.behavioral.interpreter.Op;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Os nós da árvore. Não terminais (Or, And, Not) combinam outras condições;
 * terminais (Flag, Compare, Contains, In) leem o carrinho.
 * O toString põe parênteses em tudo, para mostrar como a regra foi entendida.
 */
public final class Conditions {

    private Conditions() {
    }

    // ---------- não terminais ----------

    public record Or(Condition left, Condition right) implements Condition {
        public boolean interpret(Cart cart) {
            return left.interpret(cart) || right.interpret(cart);
        }

        public String toString() {
            return "(" + left + " ou " + right + ")";
        }
    }

    public record And(Condition left, Condition right) implements Condition {
        public boolean interpret(Cart cart) {
            return left.interpret(cart) && right.interpret(cart);
        }

        public String toString() {
            return "(" + left + " e " + right + ")";
        }
    }

    public record Not(Condition inner) implements Condition {
        public boolean interpret(Cart cart) {
            return !inner.interpret(cart);
        }

        public String toString() {
            return "não " + inner;
        }
    }

    // ---------- terminais ----------

    public record Flag(Field field) implements Condition {
        public boolean interpret(Cart cart) {
            return (Boolean) field.read(cart);
        }

        public String toString() {
            return field.word();
        }
    }

    /** literal é Double para campos numéricos e String para campos de texto: o parser garante. */
    public record Compare(Field field, Op op, Object literal) implements Condition {
        public boolean interpret(Cart cart) {
            Object value = field.read(cart);
            return literal instanceof Double d ? op.test((Double) value, d) : op.test((String) value, (String) literal);
        }

        public String toString() {
            return field.word() + " " + op.symbol() + " "
                    + (literal instanceof Double d ? Lexer.format(d) : "\"" + literal + "\"");
        }
    }

    public record Contains(Field field, String text) implements Condition {
        public boolean interpret(Cart cart) {
            return ((Set<?>) field.read(cart)).contains(text);
        }

        public String toString() {
            return field.word() + " contém \"" + text + "\"";
        }
    }

    /** Regra nova da gramática (cenário 3): uma classe e um ramo no parser. */
    public record In(Field field, List<String> options) implements Condition {
        public boolean interpret(Cart cart) {
            return options.contains((String) field.read(cart));
        }

        public String toString() {
            return field.word() + " em (" + options.stream().map(o -> "\"" + o + "\"").collect(Collectors.joining(", ")) + ")";
        }
    }
}
