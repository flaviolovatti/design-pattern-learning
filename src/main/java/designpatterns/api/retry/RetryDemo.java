package designpatterns.api.retry;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.api.retry.after.Multidao;
import designpatterns.api.retry.after.Multidao.Estrategia;
import designpatterns.api.retry.before.RetryImediato;
import designpatterns.api.retry.modern.ClienteResiliente;
import designpatterns.api.retry.modern.ClienteResiliente.Politica;
import designpatterns.api.retry.modern.ClienteResiliente.Resposta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Demo de retry com backoff exponencial, jitter e chave de idempotência em um SDK, em 4 cenários.
 * Acompanhe a saída junto com docs/api/51-retry-backoff.html.
 */
public class RetryDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_crowd();
        scenario3_policy();
        scenario4_idempotency();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o retry imediato repete tudo, até o que nunca vai funcionar");
        int[] chamadas = {0};
        try {
            RetryImediato.tentar(5, () -> {
                chamadas[0]++;
                throw new IllegalArgumentException("400: cartão inválido");
            });
        } catch (IllegalArgumentException e) {
            say("%s → o servidor recebeu %d chamadas idênticas e recusou todas", e.getMessage(), chamadas[0]);
        }
        say("com um 503, as 5 tentativas acontecem em microssegundos, sobre um servidor que acabou de cair.");
    }

    static void scenario2_crowd() {
        title("Cenário 2 — 200 clientes falharam juntos e fazem 3 retentativas: picos ou carga espalhada?");
        for (Estrategia e : Estrategia.values()) {
            int[] baldes = Multidao.tentativasPorBalde(200, 4, e, 7);
            int pico = 0;
            for (int b : baldes) pico = Math.max(pico, b);
            int maximo = pico;
            section(e + " — pico de " + pico + " retentativas em 100 ms");
            for (int i = 0; i < baldes.length; i++) {
                if (baldes[i] == 0) continue;
                say("%4d ms %s %d", i * 100, "█".repeat(Math.max(1, baldes[i] * 40 / maximo)), baldes[i]);
            }
        }
        say("o backoff sem jitter apenas empurra a multidão: ela volta junta, em ondas. Com jitter o pico cai e as ondas somem.");
    }

    static void scenario3_policy() {
        title("Cenário 3 — Java moderno: política explícita, só repete o que adianta");
        var politica = new Politica(5, 100, 1_600, 2_000);
        for (var roteiro : List.<List<Resposta>>of(
                List.of(new Resposta.Retentavel(503), new Resposta.Retentavel(429), new Resposta.Ok("pago")),
                List.of(new Resposta.Definitivo(422, "cartão recusado")),
                List.of(new Resposta.Retentavel(503), new Resposta.Retentavel(503), new Resposta.Retentavel(503), new Resposta.Retentavel(503), new Resposta.Retentavel(503)))) {
            int[] n = {0};
            List<Long> esperas = new ArrayList<>();
            var r = ClienteResiliente.executar(t -> roteiro.get(Math.min(n[0]++, roteiro.size() - 1)), politica, esperas::add, new Random(3));
            say("%d tentativa(s), esperou %d ms, parou por: %s | esperas %s", r.tentativas(), r.esperadoMs(), r.motivoDeParada(), esperas);
        }
    }

    static void scenario4_idempotency() {
        title("Cenário 4 — O timeout depois de processar: sem chave, o cliente é cobrado duas vezes");
        for (boolean comChave : new boolean[]{false, true}) {
            var servidor = new Servidor(true);
            int[] n = {0};
            var r = ClienteResiliente.executar(t -> {
                String comprovante = servidor.cobrar(comChave ? t.chaveIdempotencia() : null);
                return n[0]++ == 0 ? new Resposta.Retentavel(504) : new Resposta.Ok(comprovante);   // a 1ª resposta se perde
            }, new Politica(3, 100, 1_000, 5_000), ms -> { }, new Random(5));
            say("%s → cobranças feitas pelo servidor: %d, comprovante %s", comChave ? "com Idempotency-Key" : "sem chave          ", servidor.cobrancasFeitas, ((Resposta.Ok) r.resposta()).corpo());
        }
        say("repetir só é seguro quando a operação é idempotente: a chave é o que torna o retry de um POST seguro.");
    }
}
