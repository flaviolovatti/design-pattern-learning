package designpatterns.concurrency.immutability;

import java.util.LinkedHashMap;
import java.util.Map;

/** Os dados da demo: o console disputado na Black Friday, o kit teclado + mouse e os dois depósitos. */
public final class Sample {

    private Sample() {
    }

    public static final String KEYBOARD = "teclado";
    public static final String MOUSE = "mouse";
    public static final long KEYBOARD_CENTS = 19_990;
    public static final long MOUSE_CENTS = 9_990;

    public static final String SP = "SP";
    public static final String RJ = "RJ";
    public static final int SP_UNITS = 20;
    public static final int RJ_UNITS = 10;

    /** Tabela de preços inicial, na ordem em que o reajuste grava. */
    public static Map<String, Long> prices() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put(KEYBOARD, KEYBOARD_CENTS);
        m.put(MOUSE, MOUSE_CENTS);
        return m;
    }

    /** Reajuste de 10% do time comercial. */
    public static long plusTenPercent(long cents) {
        return cents * 110 / 100;
    }
}
