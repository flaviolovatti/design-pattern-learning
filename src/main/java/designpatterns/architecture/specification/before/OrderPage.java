package designpatterns.architecture.specification.before;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;

/** A tela do pedido: mostra o botão "Devolver"? Escrita pelo time do front, olhando a regra de memória. */
public final class OrderPage {

    public boolean showReturnButton(Order o, LocalDate today) {
        // "7 dias" contados da compra (a data que a tela já tinha à mão), e a garantia ficou de fora
        return o.status() == Order.Status.ENTREGUE && o.daysSincePurchase(today) <= 7;
    }
}
