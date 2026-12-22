package designpatterns.api.tolerant.modern;

import java.util.Map;
import java.util.Optional;

/** Tolerância tipada: o enum aberto (sealed com um caso para o desconhecido) e campos opcionais explícitos. */
public final class CobrancaCompativel {

    private CobrancaCompativel() {
    }

    // <region modern>
    public sealed interface Status {
        record Pendente() implements Status { }
        record Paga() implements Status { }
        record Cancelada() implements Status { }
        record Desconhecido(String texto) implements Status { }     // o que o servidor inventar amanhã

        static Status de(Object texto) {
            return switch (String.valueOf(texto)) {
                case "PENDENTE" -> new Pendente();
                case "PAGA" -> new Paga();
                case "CANCELADA" -> new Cancelada();
                default -> new Desconhecido(String.valueOf(texto));
            };
        }
    }

    public record Cobranca(String id, long valor, Status status, Optional<String> metodo) { }

    public static Cobranca ler(Map<String, Object> json) {
        long valor = json.get("valor") instanceof Long v ? v : (Long) json.get("valor_centavos");   // aceita o nome antigo e o novo
        return new Cobranca((String) json.get("id"), valor, Status.de(json.get("status")),
                Optional.ofNullable((String) json.get("metodo")));
    }

    /** O que fazer com cada status. O caso Desconhecido existe e obriga a decidir: aqui, tratar como "em análise". */
    public static String rotulo(Status s) {
        return switch (s) {
            case Status.Pendente p -> "aguardando pagamento";
            case Status.Paga p -> "paga";
            case Status.Cancelada c -> "cancelada";
            case Status.Desconhecido d -> "em análise (" + d.texto() + ")";
        };
    }
    // </region>
}
