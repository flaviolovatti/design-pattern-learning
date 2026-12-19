package designpatterns.structural.facade.after;

import designpatterns.structural.facade.Subsystems;
import designpatterns.structural.facade.Subsystems.World;

/**
 * DEPOIS: a fachada. Uma operação de alto nível ({@link #placeOrder}) que conhece a coreografia inteira:
 * ordem dos passos, o que compensar quando um falha, e o que pode falhar sem derrubar a venda (e-mail).
 *
 * <p>A fachada não esconde os subsistemas à força: quem precisa de algo fora do caminho comum
 * (o estorno manual do suporte) continua podendo usá-los direto. Ela só oferece o caminho certo como o mais fácil.
 */
public final class CheckoutFacade {

    public record Order(String sku, int qty, long cents, String card, String address, String email) { }

    private final World w;

    public CheckoutFacade(World world) {
        this.w = world;
    }

    public String placeOrder(Order o) {
        w.inventory().reserve(o.sku(), o.qty());
        String pay;
        try {
            pay = w.payments().charge(o.card(), o.cents());
        } catch (IllegalStateException e) {
            w.inventory().release(o.sku(), o.qty());
            return "recusado: " + e.getMessage();
        }
        String tracking;
        try {
            tracking = w.shipping().createLabel(o.address());
            w.invoicing().issue(pay, o.cents());
        } catch (IllegalStateException e) {                  // depois de cobrar: desfaz na ordem inversa
            w.payments().refund(pay);
            w.inventory().release(o.sku(), o.qty());
            return "falhou e foi desfeito: " + e.getMessage();
        }
        try {
            w.mailer().send(o.email(), "Pedido confirmado, rastreio " + tracking);
        } catch (IllegalStateException e) {                  // e-mail não desfaz venda; vai para nova tentativa
            Subsystems.log.add("e-mail: falhou (" + e.getMessage() + "), agendado para nova tentativa");
        }
        return "ok " + tracking;
    }
}
