package designpatterns.api.retry.after;

import java.util.Random;

/** Simula N clientes que falharam ao mesmo tempo e conta quantas retentativas chegam ao servidor a cada 100 ms. */
public final class Multidao {

    private Multidao() {
    }

    public enum Estrategia { IMEDIATO, BACKOFF, BACKOFF_COM_JITTER }

    public static int[] tentativasPorBalde(int clientes, int tentativas, Estrategia e, long seed) {
        Random r = new Random(seed);
        int[] baldes = new int[17];                                 // 0–1700 ms, em baldes de 100 ms
        for (int c = 0; c < clientes; c++) {
            long t = r.nextInt(30);                                 // os clientes começam quase juntos
            for (int n = 1; n <= tentativas; n++) {
                if (n > 1) baldes[(int) Math.min(t / 100, 16)]++;          // só as retentativas: a 1ª falha já aconteceu
                t += switch (e) {
                    case IMEDIATO -> 1;
                    case BACKOFF -> Backoff.espera(n, 200, 1_600, false, r);
                    case BACKOFF_COM_JITTER -> Backoff.espera(n, 200, 1_600, true, r);
                };
            }
        }
        return baldes;
    }
}
