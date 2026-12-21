package designpatterns.idioms.result.before;

import designpatterns.idioms.result.CardDeclinedException;
import designpatterns.idioms.result.CardGateway;
import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.CheckoutRequest.Line;
import designpatterns.idioms.result.Inventory;
import designpatterns.idioms.result.Sample;

/**
 * Antes: todo "não deu" vira exceção. A validação lança no primeiro problema, o esgotado lança
 * IllegalStateException, e a recusa checada do SDK é embrulhada numa RuntimeException genérica.
 * Ninguém libera a reserva quando a cobrança falha.
 */
public final class CheckoutService {

    private final Inventory inventory;
    private final CardGateway gateway;
    private int nextOrder = 5001;

    public CheckoutService(Inventory inventory, CardGateway gateway) {
        this.inventory = inventory;
        this.gateway = gateway;
    }

    public String checkout(CheckoutRequest r) {
        validate(r);
        for (Line l : r.lines()) {
            if (inventory.available(l.sku()) < l.qty()) {
                throw new IllegalStateException("sem estoque: " + l.sku());
            }
        }
        r.lines().forEach(l -> inventory.reserve(l.sku(), l.qty()));
        try {
            gateway.charge(r.card(), Sample.total(r.lines()));
        } catch (CardDeclinedException e) {
            // a checada "atrapalha" a assinatura: vira genérica, e a reserva fica para trás
            throw new RuntimeException("falha no pagamento", e);
        }
        r.lines().forEach(l -> inventory.confirm(l.sku(), l.qty()));
        return "P-" + nextOrder++;
    }

    /** Para no primeiro problema: o cliente descobre um erro por envio. */
    static void validate(CheckoutRequest r) {
        if (!r.cep().matches("\\d{5}-\\d{3}")) {
            throw new IllegalArgumentException("CEP inválido: " + r.cep());
        }
        if (r.number().isBlank()) {
            throw new IllegalArgumentException("o número do endereço é obrigatório");
        }
        for (Line l : r.lines()) {
            if (l.qty() < 1) {
                throw new IllegalArgumentException("a quantidade de " + l.sku() + " deve ser pelo menos 1");
            }
        }
    }
}
