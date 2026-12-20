package designpatterns.behavioral.interpreter.before;

import designpatterns.behavioral.interpreter.Cart;

/**
 * Antes: a regra é avaliada direto do texto, a cada checkout, com split(" ").
 * Funciona para "subtotal >= 300 e uf = \"SP\"" e para pouca coisa além disso.
 */
public final class RuleEvaluator {

    public boolean matches(String rule, Cart cart) {
        String[] t = rule.split(" ");
        Boolean acc = null;
        String pending = null;
        int i = 0;
        while (i < t.length) {
            if (t[i].equals("e") || t[i].equals("ou")) {
                pending = t[i];
                i++;
                continue;
            }
            boolean value;
            if (t[i].equals("vip")) {
                value = cart.vip();
                i++;
            } else if (t[i].equals("primeira_compra")) {
                value = cart.firstPurchase();
                i++;
            } else {
                value = condition(t[i], t[i + 1], t[i + 2], cart);
                i += 3;
            }
            // da esquerda para a direita: "a ou b e c" vira "(a ou b) e c"
            acc = acc == null ? value : pending.equals("e") ? acc && value : acc || value;
        }
        return acc;
    }

    private boolean condition(String field, String op, String raw, Cart cart) {
        String text = raw.replace("\"", "");
        return switch (field) {
            case "subtotal" -> compare(cart.subtotalCents() / 100.0, op, Double.parseDouble(text.replace(",", ".")));
            case "itens" -> compare(cart.items(), op, Double.parseDouble(text));
            case "uf" -> op.equals("=") == cart.uf().equals(text);
            case "categorias" -> cart.categories().contains(text);
            default -> throw new IllegalArgumentException("campo desconhecido: " + field);
        };
    }

    private boolean compare(double a, String op, double b) {
        return switch (op) {
            case ">=" -> a >= b;
            case "<=" -> a <= b;
            case ">" -> a > b;
            case "<" -> a < b;
            case "=" -> a == b;
            default -> a != b;
        };
    }
}
