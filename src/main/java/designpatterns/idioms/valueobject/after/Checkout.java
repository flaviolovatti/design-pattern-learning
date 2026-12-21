package designpatterns.idioms.valueobject.after;

import java.math.BigDecimal;
import java.util.List;

/**
 * Depois: o total é uma soma de Money. Um item em dólar faz a soma falhar, e quem fecha o pedido
 * converte de propósito, com a cotação do dia, antes de somar.
 */
public final class Checkout {

    private Checkout() {
    }

    public static Money total(List<Item> items) {
        Money total = Money.brl(0);
        for (Item i : items) {
            total = total.plus(i.line());
        }
        return total;
    }

    public static Money totalInBrl(List<Item> items, BigDecimal usdBrl) {
        Money total = Money.brl(0);
        for (Item i : items) {
            Money line = i.line();
            total = total.plus(line.currencyCode().equals("BRL") ? line : line.convertTo("BRL", usdBrl));
        }
        return total;
    }
}
