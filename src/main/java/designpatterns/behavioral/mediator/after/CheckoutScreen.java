package designpatterns.behavioral.mediator.after;

import designpatterns.behavioral.mediator.Pricing;
import designpatterns.behavioral.mediator.after.Components.CepField;
import designpatterns.behavioral.mediator.after.Components.CouponField;
import designpatterns.behavioral.mediator.after.Components.GiftCardField;
import designpatterns.behavioral.mediator.after.Components.Installments;
import designpatterns.behavioral.mediator.after.Components.PaymentSelector;
import designpatterns.behavioral.mediator.after.Components.PlaceOrderButton;
import designpatterns.behavioral.mediator.after.Components.ShippingOptions;
import designpatterns.behavioral.mediator.after.Components.Summary;

/**
 * O mediador concreto: a tela de checkout. Cria os componentes, recebe todos os avisos e é o único lugar
 * que sabe como eles se afetam.
 *
 * <p>Duas regras deixam a tela sempre consistente:
 * <ul>
 *   <li>{@link #changed} trata só o que é específico da origem (CEP novo → carregar o frete).</li>
 *   <li>Toda mudança termina em {@link #refresh}, que recalcula resumo, parcelas e botão juntos.
 *       Não existe "avisar o resumo e esquecer as parcelas": ou atualiza tudo, ou nada.</li>
 * </ul>
 * O cálculo de preço continua em {@link Pricing}. O mediador coordena; se começar a calcular frete e
 * desconto aqui dentro, vira o objeto-deus (cenário 3).
 */
public final class CheckoutScreen implements CheckoutMediator {

    private final long subtotal;
    public final CepField cep = new CepField(this);
    public final ShippingOptions shipping = new ShippingOptions(this);
    public final CouponField coupon = new CouponField(this);
    public final GiftCardField giftCard = new GiftCardField(this);
    public final PaymentSelector payment = new PaymentSelector(this);
    public final Summary summary = new Summary();
    public final Installments installments = new Installments();
    public final PlaceOrderButton button = new PlaceOrderButton();

    public CheckoutScreen(long subtotal) {
        this.subtotal = subtotal;
        refresh();
    }

    @Override
    public void changed(Object source) {
        if (source == cep) shipping.load(Pricing.quote(cep.cep()));
        refresh();
    }

    private void refresh() {
        Pricing.Totals t = Pricing.totals(subtotal, coupon.code(), shipping.selected(), payment.payment(), giftCard.cents());
        summary.show(t);
        installments.show(Pricing.installments(payment.payment(), t.total()));
        if (!Pricing.validCep(cep.cep())) button.set(false, "informe o CEP");
        else if (shipping.selected() == null) button.set(false, "escolha o frete");
        else if (t.total() > 0 && payment.payment() == null) button.set(false, "escolha a forma de pagamento");
        else button.set(true, t.total() == 0 ? "vale-presente cobre tudo: sem pagamento" : "");
    }

    public String placeOrder() {
        if (!button.enabled()) return "botão desabilitado: " + button.hint();
        return "pedido criado: frete " + shipping.selected().id() + ", total " + designpatterns.common.Console.brl(summary.totals().total());
    }
}
