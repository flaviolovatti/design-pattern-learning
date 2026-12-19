package designpatterns.behavioral.observer.before;

import designpatterns.behavioral.observer.Services;

/**
 * ANTES: o serviço de pedidos chama, um por um, todo mundo que precisa saber do pagamento.
 *
 * <ul>
 *   <li>Acoplamento: {@code OrderService} conhece e-mail, estoque, analytics e fidelidade.
 *       Cada time novo que quer reagir ao pagamento edita esta classe.</li>
 *   <li>Falha em cadeia: se o analytics cai, a exceção sobe, os passos seguintes não rodam
 *       e o pagamento parece ter falhado para o cliente.</li>
 *   <li>Latência somada: o cliente espera o SMTP terminar para ver "pedido confirmado".</li>
 * </ul>
 */
public class OrderService {

    public void pay(String orderId, String customer, long cents) {
        // ... cobra o cartão, grava o pedido como PAGO ...
        Services.reserveStock(orderId);
        Services.sendEmail(orderId, cents);
        Services.trackAnalytics(orderId, cents);     // se lançar, quem vem depois não roda
        Services.addLoyaltyPoints(customer, cents);
    }
}
