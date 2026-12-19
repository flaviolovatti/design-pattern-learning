package designpatterns.common;

/**
 * Helpers de saída compartilhados pelas demos, para que todas imprimam no mesmo formato.
 */
public final class Console {

    private Console() {
    }

    /** Imprime um título de cenário emoldurado por '='. */
    public static void title(String t) {
        System.out.println();
        System.out.println("=".repeat(t.length()));
        System.out.println(t);
        System.out.println("=".repeat(t.length()));
    }

    /** Imprime um subtítulo para separar as versões antes / depois / moderno dentro de um cenário. */
    public static void section(String t) {
        System.out.println();
        System.out.println("── " + t + " " + "─".repeat(Math.max(0, 60 - t.length())));
    }

    /** Formata centavos como reais: 123456 → "R$ 1.234,56". */
    public static String brl(long cents) {
        return String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %,.2f", cents / 100.0);
    }

    /** Linha indentada, para manter a saída alinhada. */
    public static void say(String fmt, Object... args) {
        System.out.println("  " + String.format(fmt, args));
    }
}
