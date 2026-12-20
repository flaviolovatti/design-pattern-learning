package designpatterns.behavioral.mediator.before;

import designpatterns.behavioral.mediator.Pricing;
import designpatterns.behavioral.mediator.Pricing.Payment;
import designpatterns.behavioral.mediator.Pricing.ShippingOption;

import java.util.List;

/**
 * ANTES: os componentes da tela de checkout, cada um com referências diretas para os outros que ele
 * acha que precisa avisar. São 16 referências entre 7 componentes (veja {@link #wire}).
 *
 * <p>Cada componente decide sozinho quem avisar, e cada um esqueceu alguém:
 * <ul>
 *   <li>{@link CouponField} avisa o resumo, mas não as parcelas: FRETEGRATIS muda o total e as parcelas
 *       continuam calculadas sobre o total antigo.</li>
 *   <li>{@link CepField} manda recarregar o frete, que zera a escolha, mas ninguém avisa o botão:
 *       ele continua habilitado sem frete escolhido.</li>
 * </ul>
 * Para saber o que acontece quando o CEP muda, é preciso seguir as chamadas por quatro classes.
 */
public final class Widgets {

    private Widgets() {
    }

    public static final class CepField {
        ShippingOptions shipping;
        String cep;

        public void type(String cep) {
            this.cep = cep;
            shipping.load(cep);              // e o botão? e as parcelas?
        }
    }

    public static final class ShippingOptions {
        Summary summary;
        Installments installments;
        PlaceOrderButton button;
        List<ShippingOption> options = List.of();
        ShippingOption selected;

        void load(String cep) {
            options = Pricing.quote(cep);
            selected = null;
            summary.refresh();               // avisa só o resumo
        }

        public void choose(String id) {
            selected = options.stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow();
            summary.refresh();
            installments.refresh();
            button.refresh();
        }

        public List<ShippingOption> options() { return options; }
        public ShippingOption selected() { return selected; }
    }

    public static final class CouponField {
        Summary summary;
        String code;

        public void apply(String code) {
            this.code = code;
            summary.refresh();               // FRETEGRATIS muda o total; as parcelas não ficam sabendo
        }
    }

    public static final class PaymentSelector {
        Summary summary;
        Installments installments;
        PlaceOrderButton button;
        Payment payment;

        public void choose(Payment p) {
            payment = p;
            summary.refresh();
            installments.refresh();
            button.refresh();
        }
    }

    public static final class Summary {
        ShippingOptions shipping;
        CouponField coupon;
        PaymentSelector payment;
        final long subtotal;
        Pricing.Totals totals;

        Summary(long subtotal) {
            this.subtotal = subtotal;
            refresh();
        }

        void refresh() {
            totals = Pricing.totals(subtotal, coupon == null ? null : coupon.code,
                    shipping == null ? null : shipping.selected, payment == null ? null : payment.payment, 0);
        }

        public Pricing.Totals totals() { return totals; }
    }

    public static final class Installments {
        Summary summary;
        PaymentSelector payment;
        String text = "escolha a forma de pagamento";

        void refresh() {
            text = Pricing.installments(payment.payment, summary.totals.total());
        }

        public String text() { return text; }
    }

    public static final class PlaceOrderButton {
        CepField cep;
        ShippingOptions shipping;
        PaymentSelector payment;
        boolean enabled;

        void refresh() {
            enabled = Pricing.validCep(cep.cep) && shipping.selected != null && payment.payment != null;
        }

        public boolean enabled() { return enabled; }

        public String click() {
            if (!enabled) return "botão desabilitado";
            return "pedido criado: frete " + (shipping.selected == null ? "NENHUM" : shipping.selected.id()) + ", total " + designpatterns.common.Console.brl(summary().totals.total());
        }

        private Summary summary() { return shipping.summary; }
    }

    /** A tela inteira, já com todos os componentes ligados entre si. */
    public record Screen(CepField cep, ShippingOptions shipping, CouponField coupon, PaymentSelector payment,
                         Summary summary, Installments installments, PlaceOrderButton button) {
    }

    /** A fiação: cada linha é uma dependência direta entre dois componentes. */
    public static Screen wire(long subtotal) {
        CepField cep = new CepField();
        ShippingOptions shipping = new ShippingOptions();
        CouponField coupon = new CouponField();
        PaymentSelector payment = new PaymentSelector();
        Summary summary = new Summary(subtotal);
        Installments installments = new Installments();
        PlaceOrderButton button = new PlaceOrderButton();
        cep.shipping = shipping;
        shipping.summary = summary; shipping.installments = installments; shipping.button = button;
        coupon.summary = summary;
        payment.summary = summary; payment.installments = installments; payment.button = button;
        summary.shipping = shipping; summary.coupon = coupon; summary.payment = payment;
        installments.summary = summary; installments.payment = payment;
        button.cep = cep; button.shipping = shipping; button.payment = payment;
        return new Screen(cep, shipping, coupon, payment, summary, installments, button);
    }
}
