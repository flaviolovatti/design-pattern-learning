package designpatterns.behavioral.mediator.modern;

import designpatterns.behavioral.mediator.Pricing;
import designpatterns.behavioral.mediator.Pricing.Payment;
import designpatterns.behavioral.mediator.Pricing.ShippingOption;

import java.util.List;

/**
 * MODERNO: o mediador como função. Os componentes não guardam estado nem avisam ninguém: emitem eventos.
 * Um único {@link #reduce} aplica o evento ao estado, e {@link #view} deriva tudo o que a tela mostra.
 *
 * <p>É o fluxo unidirecional de Redux e Elm: evento → estado → tela. O resumo, as parcelas e o botão
 * não são guardados em lugar nenhum, então não há como um deles ficar desatualizado. E o {@code switch}
 * sobre os eventos selados é exaustivo: um evento novo não compila sem tratamento.
 */
public final class Checkout {

    private Checkout() {
    }

    public sealed interface Event {
        record CepTyped(String cep) implements Event { }
        record ShippingChosen(String id) implements Event { }
        record CouponApplied(String code) implements Event { }
        record GiftCardApplied(long cents) implements Event { }
        record PaymentChosen(Payment payment) implements Event { }
    }

    /** Só o que o usuário escolheu. Nada derivado. */
    public record State(String cep, List<ShippingOption> options, ShippingOption selected, String coupon, long giftCard, Payment payment) {
        public static State initial() {
            return new State(null, List.of(), null, null, 0, null);
        }
    }

    /** Tudo o que a tela mostra, calculado do estado a cada vez. */
    public record View(Pricing.Totals totals, String installments, boolean canPlaceOrder, String hint) {
    }

    public static State reduce(State s, Event e) {
        return switch (e) {
            case Event.CepTyped(String cep) -> new State(cep, Pricing.quote(cep), null, s.coupon(), s.giftCard(), s.payment());
            case Event.ShippingChosen(String id) -> new State(s.cep(), s.options(),
                    s.options().stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow(), s.coupon(), s.giftCard(), s.payment());
            case Event.CouponApplied(String code) -> new State(s.cep(), s.options(), s.selected(), code, s.giftCard(), s.payment());
            case Event.GiftCardApplied(long cents) -> new State(s.cep(), s.options(), s.selected(), s.coupon(), cents, s.payment());
            case Event.PaymentChosen(Payment p) -> new State(s.cep(), s.options(), s.selected(), s.coupon(), s.giftCard(), p);
        };
    }

    public static View view(State s, long subtotal) {
        Pricing.Totals t = Pricing.totals(subtotal, s.coupon(), s.selected(), s.payment(), s.giftCard());
        String hint = !Pricing.validCep(s.cep()) ? "informe o CEP"
                : s.selected() == null ? "escolha o frete"
                : t.total() > 0 && s.payment() == null ? "escolha a forma de pagamento"
                : "";
        return new View(t, Pricing.installments(s.payment(), t.total()), hint.isEmpty(), hint);
    }
}
