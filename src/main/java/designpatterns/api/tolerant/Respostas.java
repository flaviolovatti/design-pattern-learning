package designpatterns.api.tolerant;

import java.util.LinkedHashMap;
import java.util.Map;

/** Respostas JSON (já lidas como mapas) de três versões da API de cobranças. */
public final class Respostas {

    private Respostas() {
    }

    /** v1: o que o SDK conhecia quando foi escrito. */
    public static Map<String, Object> v1() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", "cob_1");
        r.put("valor", 15_990L);
        r.put("status", "PAGA");
        return r;
    }

    /** v2: um campo novo e um status novo. Mudança compatível para quem lê com tolerância. */
    public static Map<String, Object> v2() {
        Map<String, Object> r = v1();
        r.put("metodo", "PIX");
        r.put("status", "ESTORNADA_PARCIAL");
        return r;
    }

    /** v3: o campo "valor" virou "valor_centavos". Mudança incompatível de verdade. */
    public static Map<String, Object> v3() {
        Map<String, Object> r = v1();
        r.put("valor_centavos", r.remove("valor"));
        return r;
    }
}
