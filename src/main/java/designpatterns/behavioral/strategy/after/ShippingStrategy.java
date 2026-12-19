package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

/**
 * DEPOIS: a interface da estratégia. Cada modalidade de frete é uma classe que implementa este contrato.
 *
 * <p>O compilador agora garante o que o switch não garantia: uma modalidade nova
 * não compila sem implementar {@link #cost} <em>e</em> {@link #days}.
 */
public interface ShippingStrategy {

    /** Identificador estável, usado na tela e no pedido. */
    String id();

    /** Custo em centavos. Só é chamado se {@link #supports} devolveu true. */
    long cost(Parcel p);

    /** Prazo em dias úteis. */
    int days(Parcel p);

    /** Regra de elegibilidade. Por padrão, toda modalidade atende todo pacote. */
    default boolean supports(Parcel p) {
        return true;
    }
}
