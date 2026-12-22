package designpatterns.api.tolerant.before;

import java.util.Map;
import java.util.Set;

/** Um leitor rígido: exige exatamente os campos conhecidos e converte o status com um enum fechado. */
public final class ClienteRigido {

    private ClienteRigido() {
    }

    public enum Status { PENDENTE, PAGA, CANCELADA }

    public record Cobranca(String id, long valor, Status status) { }

    // <region before>
    private static final Set<String> CAMPOS = Set.of("id", "valor", "status");

    public static Cobranca ler(Map<String, Object> json) {
        if (!json.keySet().equals(CAMPOS)) throw new IllegalArgumentException("campos inesperados: " + json.keySet());
        return new Cobranca((String) json.get("id"), (Long) json.get("valor"), Status.valueOf((String) json.get("status")));
    }
    // </region>
}
