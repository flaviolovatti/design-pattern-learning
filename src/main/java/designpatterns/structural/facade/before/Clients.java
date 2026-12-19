package designpatterns.structural.facade.before;

import designpatterns.structural.facade.Subsystems.World;

/**
 * ANTES: cada canal de venda orquestra os cinco subsistemas por conta própria.
 *
 * <ul>
 *   <li>O web faz certo. O app copiou e esqueceu de liberar o estoque quando o cartão é recusado:
 *       a unidade fica presa até alguém rodar um script.</li>
 *   <li>O pedido manual do admin emite a nota antes de cobrar: com cartão recusado, sobra uma NF-e
 *       de uma venda que não aconteceu.</li>
 *   <li>Os três conhecem os cinco subsistemas e a ordem entre eles. Mudar um passo é mudar três lugares.</li>
 * </ul>
 */
public final class Clients {

    private Clients() {
    }

    public static String web(World w, String sku, int qty, long cents, String card, String address, String email) {
        w.inventory().reserve(sku, qty);
        String pay;
        try {
            pay = w.payments().charge(card, cents);
        } catch (IllegalStateException e) {
            w.inventory().release(sku, qty);
            return "recusado: " + e.getMessage();
        }
        String tracking = w.shipping().createLabel(address);
        w.invoicing().issue(pay, cents);
        w.mailer().send(email, "Pedido confirmado, rastreio " + tracking);
        return "ok " + tracking;
    }

    public static String mobile(World w, String sku, int qty, long cents, String card, String address, String email) {
        w.inventory().reserve(sku, qty);
        String pay;
        try {
            pay = w.payments().charge(card, cents);
        } catch (IllegalStateException e) {
            return "recusado: " + e.getMessage();         // esqueceu o release
        }
        String tracking = w.shipping().createLabel(address);
        w.invoicing().issue(pay, cents);
        w.mailer().send(email, "Pedido confirmado, rastreio " + tracking);
        return "ok " + tracking;
    }

    public static String admin(World w, String sku, int qty, long cents, String card, String address) {
        w.inventory().reserve(sku, qty);
        w.invoicing().issue("PAY-" + cents, cents);       // nota antes do pagamento
        try {
            w.payments().charge(card, cents);
        } catch (IllegalStateException e) {
            w.inventory().release(sku, qty);
            return "recusado: " + e.getMessage();
        }
        return "ok " + w.shipping().createLabel(address);
    }
}
