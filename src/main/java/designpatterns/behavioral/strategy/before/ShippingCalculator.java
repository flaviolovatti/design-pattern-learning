package designpatterns.behavioral.strategy.before;

import designpatterns.behavioral.strategy.Parcel;

/**
 * ANTES: cada modalidade de frete é um {@code case} dentro de dois métodos diferentes.
 *
 * <p>Funciona enquanto há poucas modalidades. O problema aparece na hora de crescer:
 * <ul>
 *   <li>Toda modalidade nova obriga a editar esta classe, que todo mundo usa (viola open/closed).</li>
 *   <li>O mesmo {@code switch} existe em {@link #cost} e em {@link #days}: basta esquecer um deles
 *       e o erro só aparece em produção, como {@code IllegalArgumentException}.</li>
 *   <li>Regras de elegibilidade (motoboy só até 15 km) ficam misturadas com o cálculo.</li>
 *   <li>Não dá para testar o SEDEX isolado: o teste carrega o arquivo inteiro.</li>
 * </ul>
 */
public class ShippingCalculator {

    /** Custo em centavos. */
    public long cost(String method, Parcel p) {
        switch (method) {
            case "PAC":
                return Math.round(1500 + 250 * p.weightKg() + 2 * p.distanceKm());
            case "SEDEX":
                return Math.round(2500 + 400 * p.weightKg() + 5 * p.distanceKm());
            case "MOTOBOY":
                if (p.distanceKm() > 15 || p.weightKg() > 8) {
                    throw new IllegalArgumentException("motoboy indisponível para este pacote");
                }
                return Math.round(1200 + 150 * p.distanceKm());
            case "RETIRADA":
                return 0;
            // Requisito novo chegou: transportadora para cargas pesadas.
            // O dev adicionou aqui... e esqueceu de adicionar em days().
            case "TRANSPORTADORA":
                if (p.weightKg() < 10) {
                    throw new IllegalArgumentException("transportadora só aceita a partir de 10 kg");
                }
                return Math.round(4000 + 120 * p.weightKg() + 3 * p.distanceKm() + 0.005 * p.declaredCents());
            default:
                throw new IllegalArgumentException("modalidade desconhecida: " + method);
        }
    }

    /** Prazo em dias úteis. Repare que é o mesmo switch, mantido à mão em paralelo. */
    public int days(String method, Parcel p) {
        switch (method) {
            case "PAC":
                return 5 + p.distanceKm() / 300;
            case "SEDEX":
                return 1 + p.distanceKm() / 600;
            case "MOTOBOY":
                return 0;
            case "RETIRADA":
                return 1;
            default:
                throw new IllegalArgumentException("modalidade desconhecida: " + method);
        }
    }
}
