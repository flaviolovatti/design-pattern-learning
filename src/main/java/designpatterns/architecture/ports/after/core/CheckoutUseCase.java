package designpatterns.architecture.ports.after.core;

/**
 * Porta de entrada (driving port): o que a aplicação sabe fazer, dito na língua do negócio.
 * O site, o CSV e os testes chamam por aqui; nenhum deles sabe o que acontece do outro lado.
 */
public interface CheckoutUseCase {

    OrderResult place(PlaceOrderCommand command);
}
