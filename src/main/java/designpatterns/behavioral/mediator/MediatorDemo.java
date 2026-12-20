package designpatterns.behavioral.mediator;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.mediator.Pricing.Payment;
import designpatterns.behavioral.mediator.after.CheckoutScreen;
import designpatterns.behavioral.mediator.after.Components.CouponField;
import designpatterns.behavioral.mediator.before.Widgets;
import designpatterns.behavioral.mediator.modern.Checkout;
import designpatterns.behavioral.mediator.modern.Checkout.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo do Mediator com a tela de checkout em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/21-mediator.html.
 */
public class MediatorDemo {

    static final long SUBTOTAL = 48_900;          // R$ 489,00 em produtos
    static final String SP = "01310-100";
    static final String AC = "69900-000";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_newComponent();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada componente avisa quem lembrou de avisar");
        Widgets.Screen s = Widgets.wire(SUBTOTAL);
        say("7 componentes, 16 referências diretas entre eles (Widgets.wire).");
        s.cep().type(SP);
        s.shipping().choose("SEDEX");
        s.payment().choose(Payment.CARTAO);
        print("CEP de SP, SEDEX, cartão", s);

        section("O cliente aplica o cupom FRETEGRATIS");
        s.coupon().apply("FRETEGRATIS");
        print("depois do cupom", s);
        say("💥 Total %s, parcelas calculadas sobre %s: CouponField avisa o resumo e não as parcelas.",
                brl(s.summary().totals().total()), brl(SUBTOTAL + 3_490));

        section("O cliente troca o CEP para um endereço no Acre");
        s.cep().type(AC);
        print("depois do CEP novo", s);
        say("💥 O frete escolhido foi apagado, mas o botão continua habilitado: CepField avisa o frete,");
        say("   o frete avisa o resumo, e ninguém avisa o botão.");
        say("   clique em finalizar → %s", s.button().click());
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: os componentes só falam com o mediador");
        CheckoutScreen s = new CheckoutScreen(SUBTOTAL);
        say("7 componentes, 0 referências entre eles; cada um conhece só o CheckoutScreen.");
        s.cep.type(SP);
        s.shipping.choose("SEDEX");
        s.payment.choose(Payment.CARTAO);
        print("CEP de SP, SEDEX, cartão", s);
        s.coupon.apply("FRETEGRATIS");
        print("depois do cupom FRETEGRATIS", s);
        s.cep.type(AC);
        print("depois do CEP do Acre", s);
        say("   clique em finalizar → %s", s.placeOrder());
        s.shipping.choose("PAC");
        print("escolhendo PAC no Acre (o cupom zera o frete)", s);
        say("Toda mudança passa por changed() e termina em refresh(): resumo, parcelas e botão juntos.");
    }

    static void scenario3_newComponent() {
        title("Cenário 3 — Um componente novo, um teste isolado e o risco do objeto-deus");
        section("Requisito novo: vale-presente");
        CheckoutScreen s = new CheckoutScreen(SUBTOTAL);
        s.cep.type(SP);
        s.shipping.choose("PAC");
        s.giftCard.apply(60_000);
        print("vale-presente de R$ 600,00 numa compra de R$ 508,90", s);
        say("   clique em finalizar → %s", s.placeOrder());
        say("Custo: GiftCardField (novo, só conhece o mediador) e três pontos no CheckoutScreen:");
        say("o campo, o valor no Pricing.totals() e a regra do botão (vale cobre tudo → pagamento dispensado).");
        say("No \"antes\", o vale precisaria de referências para resumo, parcelas e botão, e o botão e");
        say("o resumo precisariam de referência para ele: 5 referências novas, e cada uma uma chance de esquecer.");

        section("Testar um componente sem a tela");
        List<Object> calls = new ArrayList<>();
        CouponField coupon = new CouponField(calls::add);
        coupon.apply("DEZ");
        say("new CouponField(calls::add).apply(\"DEZ\") → o mediador recebeu %d aviso, de %s",
                calls.size(), calls.get(0).getClass().getSimpleName());
        say("O mediador é uma interface funcional: no teste, uma lambda. Nenhum resumo, botão ou frete de verdade.");

        section("O mediador coordena, não calcula");
        say("CheckoutScreen.refresh() chama Pricing.totals() e Pricing.installments(). Se as regras de frete,");
        say("cupom e parcelas forem escritas dentro do mediador, ele vira o objeto-deus: tudo depende dele");
        say("e ele depende de tudo. O sinal é o mediador crescendo a cada regra de negócio, e não a cada componente.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: eventos selados, um reducer e a tela derivada do estado");
        List<Event> events = List.of(
                new Event.CepTyped(SP), new Event.ShippingChosen("SEDEX"), new Event.PaymentChosen(Payment.CARTAO),
                new Event.CouponApplied("FRETEGRATIS"), new Event.CepTyped(AC), new Event.ShippingChosen("PAC"),
                new Event.PaymentChosen(Payment.PIX));
        Checkout.State state = Checkout.State.initial();
        for (Event e : events) {
            state = Checkout.reduce(state, e);
            Checkout.View v = Checkout.view(state, SUBTOTAL);
            say("%-34s total %12s · %-30s · %s", e, brl(v.totals().total()), v.installments(),
                    v.canPlaceOrder() ? "pode finalizar" : "✗ " + v.hint());
        }
        say("Resumo, parcelas e botão não são guardados: view(state) calcula tudo a cada evento.");
        say("Não há o que ficar desatualizado, e o switch sobre Event é exaustivo.");
        say("A lista de eventos é também um log: reaplicar os 7 eventos reconstrói a tela (como o Command do 04).");
    }

    private static void print(String label, Widgets.Screen s) {
        Pricing.Totals t = s.summary().totals();
        say("%s:", label);
        say("    frete: %-26s total: %12s   parcelas: %-26s botão: %s", s.shipping().options().isEmpty() ? "-" :
                        s.shipping().selected() == null ? "(não escolhido)" : s.shipping().selected().toString(),
                brl(t.total()), s.installments().text(), s.button().enabled() ? "habilitado" : "desabilitado");
    }

    private static void print(String label, CheckoutScreen s) {
        Pricing.Totals t = s.summary.totals();
        say("%s:", label);
        say("    frete: %-26s total: %12s   parcelas: %-26s botão: %s",
                s.shipping.selected() == null ? "(não escolhido)" : s.shipping.selected().toString(),
                brl(t.total()), s.installments.text(), s.button.enabled() ? "habilitado" : "desabilitado (" + s.button.hint() + ")");
    }
}
