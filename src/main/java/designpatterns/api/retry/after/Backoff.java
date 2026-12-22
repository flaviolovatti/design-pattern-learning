package designpatterns.api.retry.after;

import java.util.Random;

/** A espera entre tentativas: exponencial, com teto, e opcionalmente com jitter completo. */
public final class Backoff {

    private Backoff() {
    }

    // <region after>
    /** tentativa começa em 1. Sem jitter: 100, 200, 400... Com jitter completo: um valor sorteado entre 0 e esse teto. */
    public static long espera(int tentativa, long baseMs, long tetoMs, boolean jitter, Random r) {
        long exponencial = Math.min(tetoMs, baseMs << (tentativa - 1));
        return jitter ? (long) (r.nextDouble() * exponencial) : exponencial;
    }
    // </region>
}
