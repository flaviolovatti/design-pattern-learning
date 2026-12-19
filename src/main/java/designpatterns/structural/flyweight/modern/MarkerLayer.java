package designpatterns.structural.flyweight.modern;

/**
 * MODERNO: o flyweight levado ao extremo, em estilo orientado a dados.
 *
 * <ul>
 *   <li>O estado intrínseco é um {@code enum}: cada constante já é uma instância única, criada pela JVM.</li>
 *   <li>O estado extrínseco nem vira objeto: fica em arrays primitivos paralelos (structure of arrays).
 *       Sem cabeçalho de objeto e sem referência por marcador: ~17 bytes cada, contíguos na memória.</li>
 * </ul>
 * É o formato de motores de jogos (ECS), de bibliotecas de mapas e de bancos colunares.
 * O preço: não há mais um objeto {@code Marker} para passar adiante; o código fala em índices.
 */
public final class MarkerLayer {

    public enum Status {
        ENTREGUE("#1B8656"), ATRASADO("#C13838"), EM_ROTA("#B87400"), PENDENTE("#5E5A78");

        public final String color;
        public final byte[] icon = new byte[16 * 16 * 4];

        Status(String color) {
            this.color = color;
        }
    }

    private final double[] lat;
    private final double[] lon;
    private final byte[] status;
    private int size;

    public MarkerLayer(int capacity) {
        lat = new double[capacity];
        lon = new double[capacity];
        status = new byte[capacity];
    }

    public int add(double la, double lo, Status s) {
        lat[size] = la;
        lon[size] = lo;
        status[size] = (byte) s.ordinal();
        return size++;
    }

    public Status statusOf(int i) {
        return Status.values()[status[i]];
    }

    public int size() {
        return size;
    }

    /** Uma consulta típica do mapa, sem criar nenhum objeto por marcador. */
    public int countInBox(double minLat, double maxLat, double minLon, double maxLon, Status s) {
        int n = 0;
        byte code = (byte) s.ordinal();
        for (int i = 0; i < size; i++) {
            if (status[i] == code && lat[i] >= minLat && lat[i] <= maxLat && lon[i] >= minLon && lon[i] <= maxLon) n++;
        }
        return n;
    }
}
