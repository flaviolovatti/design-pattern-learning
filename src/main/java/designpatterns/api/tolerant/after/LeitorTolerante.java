package designpatterns.api.tolerant.after;

import java.util.Map;

/** Tolerant Reader: lê só o que usa, ignora o que não conhece e escolhe com cuidado o que fazer com o que falta. */
public final class LeitorTolerante {

    private LeitorTolerante() {
    }

    public record Cobranca(String id, long valor, String status) { }

    // <region after>
    public static Cobranca ler(Map<String, Object> json) {
        String id = obrigatorio(json, "id", String.class);              // sem id não há o que fazer
        long valor = obrigatorio(json, "valor", Long.class);            // o SDK depende deste campo
        String status = json.get("status") instanceof String s ? s : "DESCONHECIDO";
        return new Cobranca(id, valor, status);                         // "metodo" e o que mais vier é ignorado
    }

    private static <T> T obrigatorio(Map<String, Object> json, String campo, Class<T> tipo) {
        Object v = json.get(campo);
        if (!tipo.isInstance(v)) throw new IllegalArgumentException("campo obrigatório ausente ou de outro tipo: " + campo);
        return tipo.cast(v);
    }
    // </region>
}
