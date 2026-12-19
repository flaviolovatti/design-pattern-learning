package designpatterns.structural.composite.before;

import java.util.ArrayList;
import java.util.List;

/**
 * ANTES: produto e kit são tipos sem nada em comum, e o carrinho trata cada um com instanceof.
 *
 * <ul>
 *   <li>O cálculo conhece a profundidade da árvore: produto no carrinho, produto dentro de kit.
 *       Kit dentro de kit (o "Home Office" que contém o "Kit Periféricos") não estava previsto
 *       e é ignorado em silêncio. O cliente leva de graça.</li>
 *   <li>Toda nova pergunta (peso, unidades, impostos) repete a mesma escada de instanceof.</li>
 * </ul>
 */
public class Cart {

    public record Product(String name, long cents, double kg) { }

    public static final class Kit {
        public final String name;
        public final double discount;
        public final List<Object> contents = new ArrayList<>();   // Product ou Kit

        public Kit(String name, double discount) {
            this.name = name;
            this.discount = discount;
        }
    }

    public final List<Object> lines = new ArrayList<>();

    public long totalCents() {
        long total = 0;
        for (Object line : lines) {
            if (line instanceof Product p) {
                total += p.cents();
            } else if (line instanceof Kit k) {
                long kitTotal = 0;
                for (Object inner : k.contents) {
                    if (inner instanceof Product p) kitTotal += p.cents();
                    // Kit dentro de Kit: ninguém escreveu o terceiro nível
                }
                total += Math.round(kitTotal * (1 - k.discount));
            }
        }
        return total;
    }

    public double totalKg() {
        double kg = 0;
        for (Object line : lines) {
            if (line instanceof Product p) kg += p.kg();
            else if (line instanceof Kit k) for (Object inner : k.contents) if (inner instanceof Product p) kg += p.kg();
        }
        return kg;
    }
}
