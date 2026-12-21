package designpatterns.architecture.domainevents;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.domainevents.Store.Audit;
import designpatterns.architecture.domainevents.after.PayOrder;
import designpatterns.architecture.domainevents.after.Wiring;
import designpatterns.architecture.domainevents.before.AdminPanel;
import designpatterns.architecture.domainevents.before.GatewayWebhook;
import designpatterns.architecture.domainevents.before.PaymentService;
import designpatterns.architecture.domainevents.modern.Orders;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo de Domain Events com o pagamento de pedidos em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/41-domain-events.html.
 */
public class DomainEventsDemo {

    static final List<String> IDS = Sample.ORDERS.stream().map(Sample.OrderData::id).toList();

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_beforeFailures();
        scenario3_after();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada canal chama os interessados do seu jeito");
        Store s = new Store();
        var app = new PaymentService(s);
        var admin = new AdminPanel(s);
        var webhook = new GatewayWebhook(s);
        for (String id : IDS) {
            switch (Sample.channel(id)) {
                case "admin" -> admin.markPaid(id);
                case "webhook" -> webhook.onPaid(id);
                default -> app.pay(id);
            }
        }
        section("Efeitos por canal (um pedido de cada)");
        for (String id : List.of("P-4001", "P-4004", "P-4005")) {
            say("%-8s %-7s → %s", id, Sample.channel(id), String.join(", ", s.effectsOf(id)));
        }
        section("O dia inteiro: 20 pedidos pagos (12 app, 4 webhook, 4 admin)");
        printAudit(s.audit(IDS));
        say("💥 4 pedidos pagos sem nota fiscal (admin), 4 sem e-mail (webhook), 8 sem pontos.");
        say("PaymentService depende de 5 sistemas; AdminPanel e GatewayWebhook, de 3 cada.");

        section("Regra nova do marketing: cupom de recompra acima de R$ 300,00");
        say("Onde mexer: PaymentService, AdminPanel e GatewayWebhook → 3 classes de pagamento");
        say("para uma regra de marketing. Esquecer uma é exatamente o que já aconteceu com a nota e os pontos.");
    }

    static void scenario2_beforeFailures() {
        title("Cenário 2 — Antes: os efeitos dentro da transação do pagamento");
        Store s = new Store();
        var app = new PaymentService(s);
        s.mailer.downFor("P-4002");
        s.db.failNextCommitAfter(1);
        say("P-4001 → %s", app.pay("P-4001"));

        section("O SMTP cai no pagamento do P-4002 (" + brl(Sample.order("P-4002").totalCents()) + ")");
        say("P-4002 → %s", app.pay("P-4002"));
        say("status no banco: %s · efeitos que ficaram: %s", s.db.status("P-4002"), String.join(", ", s.effectsOf("P-4002")));
        say("💥 Um e-mail fora do ar desfez o pagamento, mas os pontos e a separação no CD já tinham saído:");
        say("   o CD separa um pedido que, para o banco, não foi pago.");

        section("O commit falha no P-4003 (" + brl(Sample.order("P-4003").totalCents()) + ")");
        say("P-4003 → %s", app.pay("P-4003"));
        say("status no banco: %s · efeitos que ficaram: %s", s.db.status("P-4003"), String.join(", ", s.effectsOf("P-4003")));
        say("💥 A cliente recebeu \"Pedido P-4003 pago!\" e a nota foi emitida para um pedido PENDENTE.");
        Audit a = s.audit(List.of("P-4001", "P-4002", "P-4003"));
        say("3 tentativas: %d pago, %d pedido(s) não pagos com efeitos já disparados", a.paid(), a.unpaidWithSideEffects());
    }

    static void scenario3_after() {
        title("Cenário 3 — Depois: o agregado registra OrderPaid, os handlers reagem depois do commit");
        Store s = new Store();
        PayOrder pay = Wiring.payOrder(s, false);
        for (String id : IDS) {
            pay.pay(id, Sample.channel(id));
        }
        section("Os mesmos 20 pedidos, pelos mesmos 3 canais");
        for (String id : List.of("P-4001", "P-4004", "P-4005")) {
            say("%-8s %-7s → %s", id, Sample.channel(id), String.join(", ", s.effectsOf(id)));
        }
        printAudit(s.audit(IDS));
        say("Os três canais chamam PayOrder; nenhum deles sabe quais efeitos existem.");

        section("As mesmas falhas");
        Store f = new Store();
        PayOrder payF = Wiring.payOrder(f, false);
        f.mailer.downFor("P-4002");
        f.db.failNextCommitAfter(2);   // aqui o P-4002 chega ao commit: o 3º commit é o do P-4003
        say("P-4001 → %s", payF.pay("P-4001", "app"));
        say("P-4002 → %s", payF.pay("P-4002", "app"));
        say("         status: %s · efeitos: %s", f.db.status("P-4002"), effects(f, "P-4002"));
        say("P-4003 → %s", payF.pay("P-4003", "app"));
        say("         status: %s · efeitos: %s", f.db.status("P-4003"), effects(f, "P-4003"));
        Audit a = f.audit(List.of("P-4001", "P-4002", "P-4003"));
        say("3 tentativas: %d pagos, %d pedido(s) não pagos com efeitos", a.paid(), a.unpaidWithSideEffects());
        say("O e-mail que falhou volta como \"a refazer\"; o pagamento não depende dele.");

        section("A regra do cupom: um handler novo");
        Store c = new Store();
        PayOrder payC = Wiring.payOrder(c, true);
        IDS.forEach(id -> payC.pay(id, Sample.channel(id)));
        long eligible = Sample.ORDERS.stream().filter(o -> o.totalCents() >= 30_000).count();
        say("IssueRepurchaseCoupon registrado em Wiring: %d cupons para os %d pedidos a partir de R$ 300,00", c.coupons.count(), eligible);
        say("classes de pagamento alteradas: 0 · classes novas: 1 · linhas em Wiring: 1");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: eventos selados, agregado imutável e o limite do desenho");
        Store s = new Store();
        List<String> timeline = new ArrayList<>();
        var uc = new Orders.PayAndPublish(s, Orders.bus(s, timeline));
        uc.pay("P-4001", "app", false);
        uc.pay("P-4004", "webhook", false);
        uc.pay("P-4005", "admin", false);
        long pointsBefore = s.loyalty.total();
        uc.cancel("P-4004");
        uc.cancel("P-4006");
        section("Linha do tempo (switch exaustivo sobre OrderEvent)");
        timeline.forEach(t -> say("%s", t));
        say("pontos: %d → %d depois do estorno do P-4004 · P-4004 na separação: %s",
                pointsBefore, s.loyalty.total(), s.warehouse.picking("P-4004") ? "sim" : "não");

        section("O processo cai entre o commit e a publicação");
        say("P-4007 → %s", uc.pay("P-4007", "app", true));
        say("status no banco: %s · efeitos: %s", s.db.status("P-4007"), effects(s, "P-4007"));
        Audit a = s.audit(List.of("P-4001", "P-4005", "P-4007"));
        say("pagos: %d · sem nota: %d · sem e-mail: %d", a.paid(), a.paidWithoutInvoice(), a.paidWithoutMail());
        say("💥 O pedido está pago e ninguém vai saber: o evento só existia na memória do processo.");
        say("Gravar o evento na mesma transação do pedido e publicar depois é o Transactional Outbox (42).");
    }

    private static String effects(Store s, String id) {
        List<String> e = s.effectsOf(id);
        return e.isEmpty() ? "nenhum" : String.join(", ", e);
    }

    private static void printAudit(Audit a) {
        say("%-10s %-8s %-8s %-10s %-6s", "pagos", "e-mails", "pontos", "separação", "notas");
        say("%-10d %-8d %-8d %-10d %-6d", a.paid(), a.mails(), a.points(), a.picking(), a.invoices());
    }
}
