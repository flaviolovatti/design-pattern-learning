package designpatterns.behavioral.interpreter;

import java.util.Arrays;

/** Operadores de comparação da linguagem. */
public enum Op {
    GE(">="), LE("<="), NE("!="), EQ("="), GT(">"), LT("<");

    private final String symbol;

    Op(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    public static Op of(String s) {
        return Arrays.stream(values()).filter(o -> o.symbol.equals(s)).findFirst().orElseThrow();
    }

    public boolean test(double a, double b) {
        return switch (this) {
            case GE -> a >= b;
            case LE -> a <= b;
            case NE -> a != b;
            case EQ -> a == b;
            case GT -> a > b;
            case LT -> a < b;
        };
    }

    public boolean test(String a, String b) {
        return this == EQ ? a.equals(b) : !a.equals(b);
    }
}
