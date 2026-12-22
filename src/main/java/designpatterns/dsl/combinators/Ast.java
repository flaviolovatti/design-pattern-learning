package designpatterns.dsl.combinators;

import java.util.List;
import java.util.Map;

/** A árvore de um filtro como "valor > 100 and (pais = BR or tipo = FISICO)", e como avaliá-la sobre um registro. */
public sealed interface Ast {

    record Cmp(String campo, String op, Object valor) implements Ast { }

    record E(Ast a, Ast b) implements Ast { }

    record Ou(Ast a, Ast b) implements Ast { }

    record Nao(Ast a) implements Ast { }

    static boolean avaliar(Ast ast, Map<String, Object> dados) {
        return switch (ast) {
            case E e -> avaliar(e.a(), dados) && avaliar(e.b(), dados);
            case Ou o -> avaliar(o.a(), dados) || avaliar(o.b(), dados);
            case Nao n -> !avaliar(n.a(), dados);
            case Cmp c -> comparar(c, dados.get(c.campo()));
        };
    }

    private static boolean comparar(Cmp c, Object real) {
        if (real == null) return false;
        if (c.valor() instanceof Long esperado && real instanceof Number n) {
            long v = n.longValue();
            return switch (c.op()) {
                case ">" -> v > esperado;
                case "<" -> v < esperado;
                default -> v == esperado;
            };
        }
        return c.op().equals("=") && real.toString().equals(c.valor().toString());
    }

    /** Alguns pedidos para testar os filtros. */
    List<Map<String, Object>> PEDIDOS = List.of(
            Map.of("id", "p1", "valor", 150L, "pais", "BR", "tipo", "DIGITAL"),
            Map.of("id", "p2", "valor", 150L, "pais", "PT", "tipo", "FISICO"),
            Map.of("id", "p3", "valor", 150L, "pais", "PT", "tipo", "DIGITAL"),
            Map.of("id", "p4", "valor", 50L, "pais", "BR", "tipo", "FISICO"),
            Map.of("id", "p5", "valor", 50L, "pais", "PT", "tipo", "DIGITAL"));
}
