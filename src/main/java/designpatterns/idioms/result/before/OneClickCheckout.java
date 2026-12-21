package designpatterns.idioms.result.before;

import designpatterns.idioms.result.CardGateway;
import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.Inventory;
import designpatterns.idioms.result.Sample;

/**
 * A compra em 1 clique do app, escrita por outro time: reserva, tenta cobrar e, se der qualquer exceção,
 * registra um aviso e segue. O pedido fica "aguardando pagamento" e a reserva nunca é liberada.
 */
public final class OneClickCheckout {

    private final Inventory inventory;
    private final CardGateway gateway;
    private int nextOrder = 5001;
    private String lastWarning;

    public OneClickCheckout(Inventory inventory, CardGateway gateway) {
        this.inventory = inventory;
        this.gateway = gateway;
    }

    public String buy(CheckoutRequest r) {
        String id = "P-" + nextOrder++;
        r.lines().forEach(l -> inventory.reserve(l.sku(), l.qty()));
        try {
            gateway.charge(r.card(), Sample.total(r.lines()));
            r.lines().forEach(l -> inventory.confirm(l.sku(), l.qty()));
            return "pedido " + id + " confirmado";
        } catch (Exception e) {
            lastWarning = "WARN pagamento falhou, seguindo: " + e.getMessage();
            return "pedido " + id + " aguardando pagamento";
        }
    }

    public String lastWarning() {
        return lastWarning;
    }
}
