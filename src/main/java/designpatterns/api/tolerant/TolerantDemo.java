package designpatterns.api.tolerant;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.api.tolerant.after.LeitorTolerante;
import designpatterns.api.tolerant.before.ClienteRigido;
import designpatterns.api.tolerant.modern.CobrancaCompativel;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Demo do Tolerant Reader e da evolução compatível de uma API, em 4 cenários.
 * Acompanhe a saída junto com docs/api/50-tolerant-reader.html.
 */
public class TolerantDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_modern();
        scenario4_matrix();
    }

    static String tenta(Function<Map<String, Object>, Object> leitor, Map<String, Object> json) {
        try {
            return "ok → " + leitor.apply(json);
        } catch (RuntimeException e) {
            return "QUEBROU (" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")";
        }
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o leitor rígido quebra com uma mudança que o servidor considera segura");
        say("v1 (a conhecida):          %s", tenta(ClienteRigido::ler, Respostas.v1()));
        say("v2 (campo e status novos): %s", tenta(ClienteRigido::ler, Respostas.v2()));
        say("o servidor só acrescentou; o SDK, que está em produção em centenas de clientes, parou.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: o leitor tolerante ignora o que não conhece");
        say("v1: %s", tenta(LeitorTolerante::ler, Respostas.v1()));
        say("v2: %s", tenta(LeitorTolerante::ler, Respostas.v2()));
        say("v3: %s", tenta(LeitorTolerante::ler, Respostas.v3()));
        say("na v3 o campo obrigatório mudou de nome: a tolerância acaba onde o SDK depende do campo.");
    }

    static void scenario3_modern() {
        title("Cenário 3 — Java moderno: status aberto, campos opcionais e nome antigo ou novo");
        for (Map<String, Object> json : List.of(Respostas.v1(), Respostas.v2(), Respostas.v3())) {
            var c = CobrancaCompativel.ler(json);
            say("%s | %s | método: %s | valor %d", c.id(), CobrancaCompativel.rotulo(c.status()), c.metodo().orElse("—"), c.valor());
        }
        say("o status desconhecido não derruba o SDK, e o switch obriga a decidir o que ele significa.");
    }

    static void scenario4_matrix() {
        title("Cenário 4 — O que é mudança compatível, vista por três leitores");
        Map<String, Map<String, Object>> mudancas = new java.util.LinkedHashMap<>();
        mudancas.put("sem mudança", Respostas.v1());
        mudancas.put("campo novo + status novo", Respostas.v2());
        mudancas.put("campo renomeado", Respostas.v3());
        say("%-26s %-9s %-10s %s", "mudança do servidor", "rígido", "tolerante", "tolerante tipado");
        mudancas.forEach((nome, json) -> say("%-26s %-9s %-10s %s", nome,
                tenta(ClienteRigido::ler, json).startsWith("ok") ? "ok" : "quebra",
                tenta(LeitorTolerante::ler, json).startsWith("ok") ? "ok" : "quebra",
                tenta(CobrancaCompativel::ler, json).startsWith("ok") ? "ok" : "quebra"));
        say("acrescentar campo e valor de enum é compatível; renomear, remover e mudar tipo não são.");
        say("o leitor tipado só sobrevive à renomeação porque foi escrito já conhecendo os dois nomes: é uma migração, não mágica.");
    }
}
