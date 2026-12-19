package designpatterns.structural.flyweight.after;

/** O contexto: o estado extrínseco (posição) e uma referência para o estilo compartilhado. */
public record Marker(double lat, double lon, MarkerStyle style) {

    public static Marker at(double lat, double lon, String status) {
        return new Marker(lat, lon, MarkerStyle.of(status));
    }

    public String draw() {
        return style.drawAt(lat, lon);
    }
}
