package designpatterns.principles.dip;

/** Soma a latência simulada das chamadas às transportadoras, sem dormir de verdade. */
public final class Network {

    private static long elapsedMs;

    private Network() {
    }

    public static void spend(long ms) {
        elapsedMs += ms;
    }

    public static long elapsedMs() {
        return elapsedMs;
    }

    public static void reset() {
        elapsedMs = 0;
    }
}
