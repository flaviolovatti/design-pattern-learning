package designpatterns.structural.adapter;

/**
 * O alvo (target): a interface que o nosso domínio quer usar. Valores em centavos, resultado tipado,
 * chave de idempotência obrigatória. É o contrato que nenhum SDK de terceiro segue.
 */
public interface PaymentGateway {

    sealed interface Result {
        record Approved(String transactionId) implements Result { }
        record Declined(String reason) implements Result { }
        record Unavailable(String detail) implements Result { }
    }

    String name();

    Result charge(long cents, String cardToken, String idempotencyKey);
}
