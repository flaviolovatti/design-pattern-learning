package designpatterns.behavioral.strategy;

/**
 * O pacote que precisa ser entregue. Compartilhado pelas três versões (antes, depois e moderno)
 * para que a comparação seja só sobre o desenho do código.
 *
 * @param weightKg       peso em kg
 * @param distanceKm     distância do centro de distribuição até o cliente
 * @param declaredCents  valor declarado da mercadoria, em centavos (usado no seguro)
 */
public record Parcel(double weightKg, int distanceKm, long declaredCents) {
}
