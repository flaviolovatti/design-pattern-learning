package designpatterns.behavioral.chainofresponsibility;

/**
 * Um pedido de reembolso, como chega do app ou do balcão da loja.
 * Compartilhado pelas três versões para que a comparação seja só sobre quem decide e em que ordem.
 *
 * @param customer        nome do cliente
 * @param tier            categoria do cliente
 * @param amountCents     valor pedido, em centavos
 * @param hasInvoice      se o cliente anexou a nota fiscal
 * @param refundsLast30d  quantos reembolsos o cliente já pediu nos últimos 30 dias
 * @param flagged         se a conta está marcada pelo antifraude
 */
public record RefundRequest(String customer, Tier tier, long amountCents, boolean hasInvoice, int refundsLast30d, boolean flagged) {

    public enum Tier { REGULAR, VIP }
}
