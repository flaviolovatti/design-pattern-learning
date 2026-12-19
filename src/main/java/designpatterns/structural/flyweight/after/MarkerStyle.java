package designpatterns.structural.flyweight.after;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DEPOIS: o flyweight. Só o estado <b>intrínseco</b> (o que é igual para todo marcador com o mesmo status):
 * ícone, cor, tamanho. Imutável, porque é compartilhado: se um marcador pudesse mudar a cor do seu estilo,
 * mudaria a de todos.
 *
 * <p>A fábrica ({@link #of}) garante uma instância por chave. É o mesmo mecanismo de {@code Integer.valueOf}
 * e de {@code String.intern}.
 */
public final class MarkerStyle {

    private static final Map<String, MarkerStyle> CACHE = new ConcurrentHashMap<>();
    public static int iconsDecoded;

    private final String status;
    private final byte[] icon;
    private final String color;
    private final int size;

    private MarkerStyle(String status) {
        this.status = status;
        this.icon = decode(status);
        this.color = switch (status) {
            case "entregue" -> "#1B8656";
            case "atrasado" -> "#C13838";
            case "em-rota" -> "#B87400";
            default -> "#5E5A78";
        };
        this.size = 24;
    }

    public static MarkerStyle of(String status) {
        return CACHE.computeIfAbsent(status, MarkerStyle::new);
    }

    public static int cached() {
        return CACHE.size();
    }

    private static byte[] decode(String status) {
        iconsDecoded++;
        byte[] px = new byte[16 * 16 * 4];
        java.util.Arrays.fill(px, (byte) status.hashCode());
        return px;
    }

    public String status() { return status; }
    public String color() { return color; }
    public int size() { return size; }

    /** A operação recebe o estado <b>extrínseco</b> (posição) como argumento: o flyweight não o guarda. */
    public String drawAt(double lat, double lon) {
        return status + "@" + String.format(java.util.Locale.ROOT, "%.4f,%.4f", lat, lon) + " " + color + " " + size + "px (" + icon.length + " B de ícone)";
    }
}
