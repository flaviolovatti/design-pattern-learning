package designpatterns.idioms.result;

import java.util.List;

/** O que o formulário de checkout envia: endereço, itens e o cartão. */
public record CheckoutRequest(String customer, String cep, String street, String number, List<Line> lines, String card) {

    public record Line(String sku, int qty) { }

    public CheckoutRequest {
        lines = List.copyOf(lines);
    }

    public CheckoutRequest withCep(String c) {
        return new CheckoutRequest(customer, c, street, number, lines, card);
    }

    public CheckoutRequest withNumber(String n) {
        return new CheckoutRequest(customer, cep, street, n, lines, card);
    }

    public CheckoutRequest withLines(List<Line> l) {
        return new CheckoutRequest(customer, cep, street, number, l, card);
    }

    public CheckoutRequest withCard(String c) {
        return new CheckoutRequest(customer, cep, street, number, lines, c);
    }
}
