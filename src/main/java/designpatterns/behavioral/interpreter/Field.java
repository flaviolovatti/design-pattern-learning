package designpatterns.behavioral.interpreter;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/** Os campos que a linguagem de regras conhece, com o tipo de cada um. */
public enum Field {
    SUBTOTAL("subtotal", Type.NUMBER),
    ITENS("itens", Type.NUMBER),
    UF("uf", Type.TEXT),
    CATEGORIAS("categorias", Type.SET),
    VIP("vip", Type.BOOL),
    PRIMEIRA_COMPRA("primeira_compra", Type.BOOL);

    public enum Type { NUMBER, TEXT, SET, BOOL }

    private final String word;
    private final Type type;

    Field(String word, Type type) {
        this.word = word;
        this.type = type;
    }

    public String word() {
        return word;
    }

    public Type type() {
        return type;
    }

    /** Lê o valor no carrinho: Double, String, Set ou Boolean, conforme o tipo. */
    public Object read(Cart cart) {
        return switch (this) {
            case SUBTOTAL -> cart.subtotalCents() / 100.0;
            case ITENS -> (double) cart.items();
            case UF -> cart.uf();
            case CATEGORIAS -> cart.categories();
            case VIP -> cart.vip();
            case PRIMEIRA_COMPRA -> cart.firstPurchase();
        };
    }

    public static Optional<Field> byWord(String w) {
        return Arrays.stream(values()).filter(f -> f.word.equals(w)).findFirst();
    }

    public static String words() {
        return Arrays.stream(values()).map(Field::word).collect(Collectors.joining(", "));
    }
}
