package designpatterns.behavioral.mediator.after;

import designpatterns.behavioral.mediator.Pricing;
import designpatterns.behavioral.mediator.Pricing.Payment;
import designpatterns.behavioral.mediator.Pricing.ShippingOption;

import java.util.List;

/**
 * Os componentes da tela, agora sem nenhuma referência entre si. Cada um guarda o próprio estado,
 * avisa o mediador quando o usuário o altera e expõe métodos para o mediador atualizá-lo.
 *
 * <p>Compare com {@code before/Widgets}: lá eram 16 referências entre componentes; aqui, 0.
 * Cada componente tem uma referência, para o mediador.
 */
public final class Components {

    private Components() {
    }

    public static final class CepField {
        private final CheckoutMediator mediator;
        private String cep;

        public CepField(CheckoutMediator mediator) { this.mediator = mediator; }

        public void type(String cep) {
            this.cep = cep;
            mediator.changed(this);
        }

        public String cep() { return cep; }
    }

    public static final class ShippingOptions {
        private final CheckoutMediator mediator;
        private List<ShippingOption> options = List.of();
        private ShippingOption selected;

        public ShippingOptions(CheckoutMediator mediator) { this.mediator = mediator; }

        /** Chamado pelo mediador: troca as opções e limpa a escolha. Não avisa ninguém. */
        void load(List<ShippingOption> options) {
            this.options = options;
            this.selected = null;
        }

        public void choose(String id) {
            selected = options.stream().filter(o -> o.id().equals(id)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("sem opção " + id));
            mediator.changed(this);
        }

        public List<ShippingOption> options() { return options; }
        public ShippingOption selected() { return selected; }
    }

    public static final class CouponField {
        private final CheckoutMediator mediator;
        private String code;

        public CouponField(CheckoutMediator mediator) { this.mediator = mediator; }

        public void apply(String code) {
            this.code = code;
            mediator.changed(this);
        }

        public String code() { return code; }
    }

    /** O componente novo do cenário 3. Não conhece o resumo, as parcelas nem o botão. */
    public static final class GiftCardField {
        private final CheckoutMediator mediator;
        private long cents;

        public GiftCardField(CheckoutMediator mediator) { this.mediator = mediator; }

        public void apply(long cents) {
            this.cents = cents;
            mediator.changed(this);
        }

        public long cents() { return cents; }
    }

    public static final class PaymentSelector {
        private final CheckoutMediator mediator;
        private Payment payment;

        public PaymentSelector(CheckoutMediator mediator) { this.mediator = mediator; }

        public void choose(Payment p) {
            payment = p;
            mediator.changed(this);
        }

        public Payment payment() { return payment; }
    }

    /** Componentes só de exibição: o mediador escreve neles, eles não avisam ninguém. */
    public static final class Summary {
        private Pricing.Totals totals;
        void show(Pricing.Totals totals) { this.totals = totals; }
        public Pricing.Totals totals() { return totals; }
    }

    public static final class Installments {
        private String text = "";
        void show(String text) { this.text = text; }
        public String text() { return text; }
    }

    public static final class PlaceOrderButton {
        private boolean enabled;
        private String hint = "";
        void set(boolean enabled, String hint) { this.enabled = enabled; this.hint = hint; }
        public boolean enabled() { return enabled; }
        public String hint() { return hint; }
    }
}
