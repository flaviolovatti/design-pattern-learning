package designpatterns.structural.flyweight.before;

/**
 * ANTES: cada marcador de entrega no mapa carrega o seu próprio estilo, com o ícone decodificado.
 * 40.000 entregas = 40.000 cópias de 4 ícones diferentes. A memória vai quase toda em dados repetidos.
 */
public final class Marker {

    public static int iconsDecoded;

    public final double lat;
    public final double lon;
    public final String status;
    public final byte[] icon;           // bitmap 16×16 RGBA = 1 KB
    public final String color;
    public final int size;

    public Marker(double lat, double lon, String status) {
        this.lat = lat;
        this.lon = lon;
        this.status = status;
        this.icon = decodeIcon(status);
        this.color = switch (status) {
            case "entregue" -> "#1B8656";
            case "atrasado" -> "#C13838";
            case "em-rota" -> "#B87400";
            default -> "#5E5A78";
        };
        this.size = 24;
    }

    static byte[] decodeIcon(String status) {
        iconsDecoded++;
        byte[] px = new byte[16 * 16 * 4];
        java.util.Arrays.fill(px, (byte) status.hashCode());
        return px;
    }
}
