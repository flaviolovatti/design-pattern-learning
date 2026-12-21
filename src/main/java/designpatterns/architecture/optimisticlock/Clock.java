package designpatterns.architecture.optimisticlock;

/** Relógio de mentira em minutos desde a meia-noite, para a demo ser determinística. */
public final class Clock {

    private int minutes;

    public Clock(int hour, int minute) {
        minutes = hour * 60 + minute;
    }

    public int now() {
        return minutes;
    }

    public void set(int hour, int minute) {
        minutes = hour * 60 + minute;
    }

    public static String hhmm(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    @Override
    public String toString() {
        return hhmm(minutes);
    }
}
