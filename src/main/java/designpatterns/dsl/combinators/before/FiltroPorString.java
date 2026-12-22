package designpatterns.dsl.combinators.before;

import java.util.Map;

/** Um "parser" feito de split: sem precedência, sem parênteses, sem mensagem de erro útil. */
public final class FiltroPorString {

    private FiltroPorString() {
    }

    // <region before>
    public static boolean aceita(String filtro, Map<String, Object> dados) {
        for (String ou : filtro.split(" or ")) {              // "or" primeiro: acidentalmente certo...
            boolean todos = true;
            for (String e : ou.split(" and ")) {
                String[] p = e.trim().split(" ");               // campo op valor
                Object real = dados.get(p[0]);
                boolean ok = p[1].equals("=") ? String.valueOf(real).equals(p[2])
                        : p[1].equals(">") ? ((Number) real).longValue() > Long.parseLong(p[2])
                        : ((Number) real).longValue() < Long.parseLong(p[2]);
                todos &= ok;                                    // ...mas com "(" o campo vira "(valor" e quebra
            }
            if (todos) return true;
        }
        return false;
    }
    // </region>
}
