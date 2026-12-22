package designpatterns.api.retry.modern;

import designpatterns.api.retry.after.Backoff;

import java.util.Random;
import java.util.UUID;
import java.util.function.Function;

/** Um cliente com política explícita: o que repetir, quanto esperar, quanto tempo no total, e a mesma chave de idempotência. */
public final class ClienteResiliente {

    private ClienteResiliente() {
    }

    // <region modern>
    public sealed interface Resposta {
        record Ok(String corpo) implements Resposta { }
        record Retentavel(int codigo) implements Resposta { }        // 429, 503, timeout
        record Definitivo(int codigo, String motivo) implements Resposta { }   // 400, 401, 404, 422
    }

    public record Politica(int maximoDeTentativas, long baseMs, long tetoMs, long prazoTotalMs) { }

    public record Tentativa(String chaveIdempotencia, int numero) { }

    public record Resultado(Resposta resposta, int tentativas, long esperadoMs, String motivoDeParada) { }

    @FunctionalInterface
    public interface Dormidor {
        void dormir(long ms);
    }

    public static Resultado executar(Function<Tentativa, Resposta> transporte, Politica p, Dormidor relogio, Random r) {
        String chave = UUID.nameUUIDFromBytes(Long.toString(r.nextLong()).getBytes()).toString();   // a MESMA em todas as tentativas
        long esperado = 0;
        for (int n = 1; n <= p.maximoDeTentativas(); n++) {
            Resposta resp = transporte.apply(new Tentativa(chave, n));
            switch (resp) {
                case Resposta.Ok ok -> {
                    return new Resultado(ok, n, esperado, "sucesso");
                }
                case Resposta.Definitivo d -> {
                    return new Resultado(d, n, esperado, "erro definitivo: não adianta repetir");
                }
                case Resposta.Retentavel rt -> {
                    if (n == p.maximoDeTentativas()) return new Resultado(rt, n, esperado, "tentativas esgotadas");
                    long espera = Backoff.espera(n, p.baseMs(), p.tetoMs(), true, r);
                    if (esperado + espera > p.prazoTotalMs()) return new Resultado(rt, n, esperado, "prazo total estourado");
                    relogio.dormir(espera);
                    esperado += espera;
                }
            }
        }
        throw new IllegalStateException("inalcançável");
    }
    // </region>
}
