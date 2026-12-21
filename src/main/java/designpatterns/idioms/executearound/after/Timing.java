package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Store;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * Execute Around para medição: anota o tempo antes, roda, e registra a duração também quando falha.
 * Usa o relógio simulado da Store, então os números da demo não dependem da máquina.
 */
public final class Timing {

    private Timing() {
    }

    public static <T> T timed(Store clock, List<String> log, String name, Callable<T> work) throws Exception {
        long t0 = clock.clockMs();
        String outcome = "ok";
        try {
            return work.call();
        } catch (Exception e) {
            outcome = "falhou";
            throw e;
        } finally {
            log.add(name + " · " + outcome + " · " + (clock.clockMs() - t0) + " ms");
        }
    }
}
