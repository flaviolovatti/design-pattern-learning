package designpatterns.architecture.servicelayer;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.servicelayer.after.AppCancelController;
import designpatterns.architecture.servicelayer.after.ExpireUnpaidJob;
import designpatterns.architecture.servicelayer.after.MarketplaceWebhook;
import designpatterns.architecture.servicelayer.after.OrderService;
import designpatterns.architecture.servicelayer.after.ShopAdapters;
import designpatterns.architecture.servicelayer.after.SupportCli;
import designpatterns.architecture.servicelayer.modern.Cancellations;
import designpatterns.architecture.servicelayer.modern.Cancellations.CancelOrder;
import designpatterns.architecture.servicelayer.modern.Cancellations.Command;
import designpatterns.architecture.servicelayer.modern.Cancellations.ExpireOrder;
import designpatterns.architecture.servicelayer.modern.Cancellations.Outcome;
import designpatterns.architecture.servicelayer.modern.EntryPoints;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Service Layer com o cancelamento de pedidos em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/30-service-layer.html.
 */
public class ServiceLayerDemo {

    static final Actor ANA = Actor.customer("ana");
    static final Actor LEO = Actor.intern("léo");
    static final Actor MARTA = Actor.support("marta");

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_newChannel();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: três pontos de entrada, três cópias do cancelamento");
        Shop shop = Sample.shop();
        var app = new designpatterns.architecture.servicelayer.before.AppCancelController(shop);
        var job = new designpatterns.architecture.servicelayer.before.ExpireUnpaidJob(shop);
        var cli = new designpatterns.architecture.servicelayer.before.SupportCli(shop);

        section("App: a ana cancela o P-2001 (PAGO, " + brl(shop.order("P-2001").totalCents) + ")");
        say("→ %s", app.handle("P-2001", ANA));
        trace(shop);
        say("💥 Cancelado e ainda cobrado: o controller não estorna. Cobrança de pedido cancelado: %s", brl(shop.chargedForCancelled()));

        section("Job: expira pedidos sem pagamento há mais de 24 h");
        say("→ %s", job.run());
        trace(shop);
        say("💥 %d unidades do P-2002 continuam reservadas para um pedido cancelado: ninguém consegue vendê-las.", shop.stuckUnits());

        section("CLI: o estagiário léo cancela o P-2003 (ENVIADO, " + brl(shop.order("P-2003").totalCents) + ")");
        say("→ %s", cli.cancel("P-2003", LEO));
        trace(shop);
        say("💥 Sem checagem de permissão nem de status: o monitor está a caminho e o dinheiro já voltou (%s).", brl(shop.refunded("P-2003")));

        section("CLI: a atendente marta cancela o P-2004 com o gateway fora do ar");
        shop.failNextRefunds(1);
        say("→ %s", cli.cancel("P-2004", MARTA));
        trace(shop);
        say("💥 O davi recebeu \"cancelado\", mas o P-2004 continua %s e cobrado: o e-mail saiu antes do resto falhar.",
                shop.order("P-2004").status);

        section("Quem faz o quê");
        say("%-34s %-6s %-6s %s", "passo", "app", "job", "cli");
        String[][] rows = {
                {"checa permissão", "✓", "—", "✗"},
                {"recusa pedido enviado", "✓", "—", "✗"},
                {"estorna se pago", "✗", "—", "✓"},
                {"libera a reserva de estoque", "✓", "✗", "✓"},
                {"grava auditoria", "✓", "✗", "✓"},
                {"usa transação", "✓", "✗", "✗"},
                {"avisa o cliente depois de gravar", "✓", "✓", "✗"},
        };
        for (String[] r : rows) {
            say("%-34s %-6s %-6s %s", r[0], r[1], r[2], r[3]);
        }
        say("Resultado: %s cobrados de pedidos cancelados, %d unidades presas, %d pedido enviado cancelado, %d e-mail mentindo.",
                brl(shop.chargedForCancelled()), shop.stuckUnits(), shop.shippedButCancelled().size(), shop.lyingEmails().size());
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: um OrderService, e os pontos de entrada só traduzem");
        Shop shop = Sample.shop();
        OrderService service = service(shop);
        var app = new AppCancelController(service);
        var job = new ExpireUnpaidJob(service);
        var cli = new SupportCli(service);

        section("App: a ana cancela o P-2001");
        say("→ %s", app.handle("P-2001", ANA));
        trace(shop);

        section("Job");
        job.run().forEach(l -> say("→ %s", l));

        section("CLI: o estagiário léo tenta o P-2003; depois a marta tenta");
        say("léo   → %s", cli.cancel("P-2003", "cliente pediu", LEO));
        say("marta → %s", cli.cancel("P-2003", "cliente pediu", MARTA));
        shop.takeTrace();

        section("CLI: a marta cancela o P-2004 com o gateway fora do ar, e de novo depois");
        shop.failNextRefunds(1);
        say("1ª → %s", cli.cancel("P-2004", "produto em falta", MARTA));
        trace(shop);
        say("status do P-2004: %s · e-mails para o davi: %d", shop.order("P-2004").status,
                shop.emails().stream().filter(e -> e.startsWith("davi")).count());
        say("2ª → %s", cli.cancel("P-2004", "produto em falta", MARTA));
        shop.takeTrace();

        say("Resultado: %s cobrados de pedidos cancelados, %d unidades presas, %d pedido enviado cancelado, %d e-mail mentindo.",
                brl(shop.chargedForCancelled()), shop.stuckUnits(), shop.shippedButCancelled().size(), shop.lyingEmails().size());
        say("A ordem é a mesma para todos: carregar, autorizar, Order.cancel(), estornar, liberar, salvar, auditar, COMMIT, e-mail.");
    }

    static void scenario3_newChannel() {
        title("Cenário 3 — Um quarto ponto de entrada e uma regra nova, cada um num lugar");
        Shop shop = Sample.shop();
        OrderService service = service(shop);
        var hook = new MarketplaceWebhook(service);
        var cli = new SupportCli(service);

        section("Webhook do marketplace: o comprador do P-2005 desistiu");
        say("→ %s", hook.onBuyerCancelled("P-2005"));
        trace(shop);
        say("O MarketplaceWebhook tem uma chamada ao serviço e herdou transação, estoque, auditoria e e-mail.");
        say("de novo → %s", hook.onBuyerCancelled("P-2005"));
        shop.takeTrace();

        section("Regra nova da operação: todo cancelamento precisa de motivo");
        say("cli sem motivo → %s", cli.cancel("P-2004", "  ", MARTA));
        say("A validação entrou no OrderService.cancel; app, job, CLI e webhook passaram a obedecer sem mudar uma linha.");

        section("Onde mora cada coisa");
        say("%-30s %s", "Order.cancel()", "regra do negócio: enviado não cancela, cancelado não cancela de novo");
        say("%-30s %s", "OrderService.cancel()", "transação, permissão, sequência dos passos, motivo obrigatório");
        say("%-30s %s", "controller, job, CLI, webhook", "ler a entrada e traduzir o resultado (HTTP, log, mensagem)");
        say("Se \"enviado não cancela\" fosse um if dentro do serviço, o Order viraria um saco de getters (modelo anêmico)");
        say("e o próximo serviço que mudasse status (devolução, troca) teria de lembrar da regra de novo.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: comandos como records e resultado selado");
        Shop shop = Sample.shop();
        Cancellations handler = new Cancellations(shop);
        List<Command> commands = List.of(
                new CancelOrder("P-2001", "pedido pelo app", ANA),
                new ExpireOrder("P-2002"),
                new ExpireOrder("P-2005"),
                new CancelOrder("P-2003", "cliente pediu", LEO),
                new CancelOrder("P-2003", "cliente pediu", MARTA),
                new CancelOrder("P-2004", "produto em falta", MARTA),
                new CancelOrder("P-9999", "teste", MARTA));
        say("%-44s %-54s %s", "comando", "resultado", "app (HTTP) · job (log) · cli");
        for (Command c : commands) {
            if (c instanceof CancelOrder co && co.orderId().equals("P-2004")) {
                shop.failNextRefunds(1);
            }
            Outcome o = handler.handle(c);
            say("%-44s %-54s %s · %s · %s", show(c), show(o), EntryPoints.http(o), EntryPoints.jobLine(o), EntryPoints.cli(o));
        }
        shop.takeTrace();
        say("Recusa, permissão negada, pedido inexistente e gateway fora são valores, não exceções:");
        say("o switch de cada ponto de entrada é exaustivo, e um resultado novo não compila até os três decidirem o que mostrar.");
        try {
            new CancelOrder("P-2004", "", MARTA);
        } catch (IllegalArgumentException e) {
            say("new CancelOrder(\"P-2004\", \"\", marta) → %s (o comando inválido nem chega a existir)", e.getMessage());
        }
    }

    private static String show(Command c) {
        return switch (c) {
            case CancelOrder(var id, var reason, var actor) -> "CancelOrder(" + id + ", " + actor.name() + ")";
            case ExpireOrder(var id) -> "ExpireOrder(" + id + ")";
        };
    }

    private static String show(Outcome o) {
        return switch (o) {
            case Cancellations.Cancelled(var id, var refunded, var units) -> "Cancelled(estorno " + brl(refunded) + ", " + units + " un.)";
            case Cancellations.Rejected(var id, var reason) -> "Rejected(" + reason.replace(id + " ", "") + ")";
            case Cancellations.Forbidden(var id, var actor) -> "Forbidden(" + actor.name() + ")";
            case Cancellations.NotFound(var id) -> "NotFound";
            case Cancellations.Unavailable(var id, var what) -> "Unavailable(" + what + ")";
        };
    }

    static OrderService service(Shop shop) {
        var a = new ShopAdapters(shop);
        return new OrderService(a, a, a, a, a, a);
    }

    private static void trace(Shop shop) {
        shop.takeTrace().forEach(l -> say("    %s", l));
    }
}
