package designpatterns.structural.facade;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.structural.facade.Subsystems.World;
import designpatterns.structural.facade.after.CheckoutFacade;
import designpatterns.structural.facade.before.Clients;
import designpatterns.structural.facade.modern.Checkout;

import java.util.Locale;

/**
 * Demo do Facade com o checkout em 4 cenários.
 * Acompanhe a saída junto com docs/structural/14-facade.html.
 */
public class FacadeDemo {

    static final String GOOD = "tok_4242", BAD = "tok_0000";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_facade();
        scenario3_failures();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada canal orquestra os cinco subsistemas");
        World w = World.fresh();
        say("web,    cartão recusado: %s", Clients.web(w, "FONE-01", 1, 19_990, BAD, "Rua A, 10", "ana@x.com"));
        say("        unidades presas no estoque: %d", w.inventory().reservedUnits());
        say("mobile, cartão recusado: %s", Clients.mobile(w, "FONE-01", 1, 19_990, BAD, "Rua A, 10", "ana@x.com"));
        say("        unidades presas no estoque: %d  💥 o app esqueceu de liberar", w.inventory().reservedUnits());
        Subsystems.log.clear();
        say("admin,  cartão recusado: %s", Clients.admin(w, "CABO-02", 2, 9_980, BAD, "Rua B, 20"));
        Subsystems.log.forEach(l -> say("        %s", l));
        say("        💥 NF-e emitida para uma venda que não aconteceu (nota antes do pagamento)");
    }

    static void scenario2_facade() {
        title("Cenário 2 — Depois: uma fachada com a coreografia certa");
        World w = World.fresh();
        CheckoutFacade facade = new CheckoutFacade(w);
        say("web, mobile e admin agora são uma linha: facade.placeOrder(order)");
        say("cartão bom:     %s", facade.placeOrder(new CheckoutFacade.Order("FONE-01", 1, 19_990, GOOD, "Rua A, 10", "ana@x.com")));
        say("cartão recusado: %s", facade.placeOrder(new CheckoutFacade.Order("FONE-01", 1, 19_990, BAD, "Rua A, 10", "ana@x.com")));
        Subsystems.log.forEach(l -> say("  %s", l));
        say("unidades reservadas: %d (só a do pedido aprovado)", w.inventory().reservedUnits());

        section("Os subsistemas continuam acessíveis para o que foge do caminho comum");
        w.payments().refund("PAY-19990");
        say("suporte fez um estorno manual direto em Payments: %s", Subsystems.log.getLast());
    }

    static void scenario3_failures() {
        title("Cenário 3 — Falha depois de cobrar, e falha que não importa");
        World w = World.fresh();
        w.invoicing().sefazDown = true;
        CheckoutFacade facade = new CheckoutFacade(w);
        say("SEFAZ fora do ar: %s", facade.placeOrder(new CheckoutFacade.Order("FONE-01", 1, 19_990, GOOD, "Rua A, 10", "ana@x.com")));
        Subsystems.log.forEach(l -> say("  %s", l));
        say("  reservadas: %d. Cobrou, não conseguiu emitir nota, estornou e liberou: na ordem inversa.", w.inventory().reservedUnits());

        World w2 = World.fresh();
        w2.mailer().smtpDown = true;
        say("SMTP fora do ar:  %s", new CheckoutFacade(w2).placeOrder(new CheckoutFacade.Order("CABO-02", 1, 4_990, GOOD, "Rua B, 20", "bia@x.com")));
        say("  %s", Subsystems.log.getLast());
        say("  Decidir que e-mail não desfaz venda é regra de negócio. Agora ela mora num lugar só.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: resultado selado e passos com compensação");
        World w = World.fresh();
        w.invoicing().sefazDown = true;
        Checkout checkout = new Checkout(w);
        for (String card : new String[]{GOOD, BAD}) {
            Checkout.Outcome out = checkout.place("FONE-01", 1, 19_990, card, "Rua A, 10");
            String msg = switch (out) {          // exaustivo: um resultado novo obriga a tratar aqui
                case Checkout.Outcome.Placed p -> "pedido feito, rastreio " + p.tracking() + ", nota " + p.invoice();
                case Checkout.Outcome.Declined d -> "recusado: " + d.reason();
                case Checkout.Outcome.RolledBack r -> "falhou em [" + r.failedStep() + "], desfeitos: " + r.undone();
            };
            say("%s → %s", card, msg);
        }
        w.invoicing().sefazDown = false;
        say("SEFAZ de volta → %s", checkout.place("FONE-01", 1, 19_990, GOOD, "Rua A, 10"));
    }
}
