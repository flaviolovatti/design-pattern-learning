package designpatterns.principles.dip;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * O relógio do sistema operacional da máquina onde o código roda. A demo o ajusta para simular
 * a hora em que o CI executa os testes; o código de teste não manda nele.
 * Na vida real, é o que {@code LocalDateTime.now()} lê.
 */
public final class ServerClock {

    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    private static Clock clock = at(LocalTime.of(10, 0));

    private ServerClock() {
    }

    /** Só a demo chama: "o CI rodou a esta hora". */
    public static void setTime(LocalTime time) {
        clock = at(time);
    }

    public static Clock clock() {
        return clock;
    }

    public static Clock at(LocalTime time) {
        return Clock.fixed(TODAY.atTime(time).atZone(ZONE).toInstant(), ZONE);
    }
}
