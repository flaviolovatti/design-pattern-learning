package designpatterns.architecture.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Procura no JSON os campos que só a loja deveria ver. */
public final class Leaks {

    private Leaks() {
    }

    public static final Set<String> INTERNAL = Set.of(
            "cpf", "passwordHash", "fraudScore", "internalNotes", "costCents", "supplierCode", "carrierCostCents");

    /** Caminho de cada ocorrência, como "customer.cpf" ou "items[0].product.costCents". */
    public static List<String> paths(Object tree) {
        List<String> out = new ArrayList<>();
        walk(tree, "", out);
        return out;
    }

    private static void walk(Object t, String at, List<String> out) {
        if (t instanceof Map<?, ?> m) {
            m.forEach((k, v) -> {
                String p = at.isEmpty() ? String.valueOf(k) : at + "." + k;
                if (INTERNAL.contains(String.valueOf(k))) {
                    out.add(p);
                }
                walk(v, p, out);
            });
        } else if (t instanceof List<?> l) {
            for (int i = 0; i < l.size(); i++) {
                walk(l.get(i), at + "[" + i + "]", out);
            }
        }
    }
}
