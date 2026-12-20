package designpatterns.architecture.ports.after.core;

/**
 * Porta de saída (driven port): cobrar. O núcleo diz o que precisa, em centavos e com três
 * respostas possíveis; reais, Map de strings, status HTTP e exceção ficam no adaptador.
 */
public interface PaymentGateway {

    enum Status { APPROVED, DECLINED, UNAVAILABLE }

    record Charge(Status status, String transactionId) {
    }

    Charge charge(String paymentToken, long amountCents);
}
