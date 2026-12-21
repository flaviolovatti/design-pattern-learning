package designpatterns.principles.dip.after.domain;

/**
 * A abstração que a regra precisa, escrita pelo domínio e na língua dele: centavos, CEP e gramas.
 * Quem implementa é a infraestrutura; o domínio não sabe quem.
 */
public interface ShippingQuotes {

    /** Cotação em centavos, ou {@link Unavailable} se a transportadora não respondeu. */
    long quoteCents(String cep, int weightGrams);

    String carrier();

    final class Unavailable extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public Unavailable(String reason) {
            super(reason);
        }
    }
}
