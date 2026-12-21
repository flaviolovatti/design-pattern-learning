package designpatterns.principles.srp;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.principles.srp.Sample.RawOrder;
import designpatterns.principles.srp.after.InvoiceGenerator;
import designpatterns.principles.srp.after.MarketingEmail;
import designpatterns.principles.srp.after.Order;
import designpatterns.principles.srp.after.OrderCompletion;
import designpatterns.principles.srp.after.OrderStore;
import designpatterns.principles.srp.after.RevenueReport;
import designpatterns.principles.srp.after.TaxCalculator;
import designpatterns.principles.srp.after.TaxCalculatorV2;
import designpatterns.principles.srp.before.OrderProcessor;
import designpatterns.principles.srp.before.OrderProcessorV2;
import designpatterns.principles.srp.modern.Finance;
import designpatterns.principles.srp.modern.Fiscal;
import designpatterns.principles.srp.modern.Marketing;
import designpatterns.principles.srp.modern.Orders;
import designpatterns.principles.srp.modern.Overkill;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo do SRP com o fechamento de pedidos da loja em 4 cenários: três equipes (fiscal, financeiro e marketing)
 * pedindo mudanças na mesma classe. Acompanhe a saída junto com docs/principles/33-srp.html.
 */
public class SrpDemo {

    static final String EXAMPLE = "P-3004";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_oneClassThreeActors();
        scenario2_fiscalTicketBefore();
        scenario3_oneClassPerActor();
        scenario4_modern();
    }

    static void scenario1_oneClassThreeActors() {
        title("Cenário 1 — Antes: uma classe, três atores");
        say("%-26s %s", "método do OrderProcessor", "quem pede mudança");
        for (String[] r : List.of(
                new String[]{"netAmount(line)", "fiscal + financeiro + marketing (compartilhado)"},
                new String[]{"taxCents(), invoice()", "fiscal"},
                new String[]{"revenueCents()", "financeiro"},
                new String[]{"marketingEmail()", "marketing"},
                new String[]{"process()", "quem cuida do banco e do e-mail"})) {
            say("%-26s %s", r[0], r[1]);
        }

        section("Testar só a conta do imposto do " + EXAMPLE);
        RawOrder raw = find(EXAMPLE);
        Database db = new Database();
        MailServer mail = new MailServer();
        OrderProcessor p = new OrderProcessor(raw, db, mail);
        say("new OrderProcessor(pedido, new Database(), new MailServer()).taxCents() → %s", brl(p.taxCents()));
        say("💥 O construtor exige um banco e um servidor de e-mail para fazer uma multiplicação.");
        p.process();
        say("E para ver o texto do e-mail o teste chama process(): %d linhas gravadas, %d e-mail enviado.", db.writes(), mail.sent().size());

        section("O dia de hoje com a classe original");
        Totals t = runBefore(false);
        say("%d pedidos, %d com cupom", Sample.ORDERS, couponOrders());
        say("ICMS nas notas: %s", brl(t.tax));
        say("receita no relatório: %s · cobrado no gateway: %s %s", brl(t.revenue), brl(t.gateway), t.revenue == t.gateway ? "✓" : "✗");
        say("e-mail do %s: %s", EXAMPLE, new OrderProcessor(raw, new Database(), new MailServer()).marketingEmail());
    }

    static void scenario2_fiscalTicketBefore() {
        title("Cenário 2 — Antes: o ticket FISCAL-482 muda um helper compartilhado");
        say("FISCAL-482: \"o cupom é desconto condicionado e não reduz a base do ICMS; arredonde o imposto por item\".");
        say("O commit mexe em 2 métodos: taxCents() e netAmount(), que parecia ser \"do imposto\".");
        Totals v1 = runBefore(false);
        Totals v2 = runBefore(true);

        section("O que o fiscal pediu");
        say("ICMS do dia: %s → %s (+%s) ✓ era isso que o fiscal queria", brl(v1.tax), brl(v2.tax), brl(v2.tax - v1.tax));

        section("O que mudou sem ninguém pedir");
        say("💥 receita no relatório: %s → %s; o gateway cobrou %s (+%s que não existem)",
                brl(v1.revenue), brl(v2.revenue), brl(v2.gateway), brl(v2.revenue - v2.gateway));
        say("💥 total gravado errado em %d de %d pedidos na tabela orders", v2.wrongStored, Sample.ORDERS);
        say("💥 e-mails errados: %d de %d (todos os pedidos com cupom)", v2.wrongEmails, Sample.ORDERS);
        RawOrder raw = find(EXAMPLE);
        say("  %s antes: %s", EXAMPLE, new OrderProcessor(raw, new Database(), new MailServer()).marketingEmail());
        say("  %s depois: %s", EXAMPLE, new OrderProcessorV2(raw, new Database(), new MailServer()).marketingEmail());
        say("O marketing e o financeiro não pediram nada, e os testes do fiscal passaram.");
        say("A mudança de um ator quebrou dois outros porque os três dependiam do mesmo helper.");
    }

    static void scenario3_oneClassPerActor() {
        title("Cenário 3 — Depois: uma classe por ator");
        say("%-12s %-36s %s", "ator", "classe", "muda quando");
        say("%-12s %-36s %s", "fiscal", "TaxCalculator, InvoiceGenerator", "a lei ou o contador mudam a regra");
        say("%-12s %-36s %s", "financeiro", "RevenueReport", "muda o critério de receita");
        say("%-12s %-36s %s", "marketing", "MarketingEmail", "muda a comunicação");
        say("%-12s %-36s %s", "(fatos)", "Order, Line: cobrado, cupom", "muda o checkout");
        say("%-12s %-36s %s", "banco", "OrderStore", "muda o esquema");

        List<Order> orders = Sample.orders().stream().map(Order::from).toList();
        section("O mesmo ticket FISCAL-482, agora só no TaxCalculator");
        long tax1 = 0, tax2 = 0;
        int emailsChanged = 0;
        MarketingEmail email = new MarketingEmail();
        InvoiceGenerator inv1 = new InvoiceGenerator(new TaxCalculator());
        InvoiceGenerator inv2 = new InvoiceGenerator(new TaxCalculatorV2());
        for (Order o : orders) {
            tax1 += inv1.taxCents(o);
            tax2 += inv2.taxCents(o);
            String original = new OrderProcessor(find(o.id()), new Database(), new MailServer()).marketingEmail();
            if (!email.body(o).equals(original)) {
                emailsChanged++;
            }
        }
        long revenue = new RevenueReport().dailyRevenueCents(orders);
        long gateway = Sample.orders().stream().mapToLong(Sample::chargedByGateway).sum();
        Totals before = runBefore(true);
        say("ICMS do dia: %s → %s (+%s) ✓ igual ao do cenário 2: %s", brl(tax1), brl(tax2), brl(tax2 - tax1), tax2 == before.tax ? "sim" : "não");
        say("receita no relatório: %s · gateway: %s %s", brl(revenue), brl(gateway), revenue == gateway ? "✓" : "✗");
        say("e-mails diferentes do original: %d de %d", emailsChanged, orders.size());
        Order ex = orders.stream().filter(o -> o.id().equals(EXAMPLE)).findFirst().orElseThrow();
        say("  %s: %s", EXAMPLE, email.body(ex));
        say("  %s", inv2.invoice(ex));
        say("A base fiscal tem método próprio no TaxCalculator; o cobrado é um fato do pedido, que o fiscal não edita.");

        section("Testar a conta do imposto");
        say("new TaxCalculatorV2().taxCents(pedido) → %s, sem banco e sem e-mail", brl(new TaxCalculatorV2().taxCents(ex)));

        section("Fechar os 200 pedidos pela fachada fina");
        Database db = new Database();
        MailServer mail = new MailServer();
        OrderCompletion completion = new OrderCompletion(new OrderStore(db), inv2, email, mail);
        orders.forEach(completion::complete);
        say("OrderCompletion: %d linhas gravadas, %d e-mails; nenhuma regra dentro dela.", db.writes(), mail.sent().size());
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: o pedido como record, um módulo por ator, e o exagero");
        List<Orders.Order> orders = Sample.orders().stream().map(Orders.Order::from).toList();
        long t1 = orders.stream().mapToLong(o -> Fiscal.tax(o, Fiscal.CURRENT)).sum();
        long t2 = orders.stream().mapToLong(o -> Fiscal.tax(o, Fiscal.FISCAL_482)).sum();
        say("Fiscal.tax(pedido, CURRENT)    → %s no dia", brl(t1));
        say("Fiscal.tax(pedido, FISCAL_482) → %s no dia", brl(t2));
        say("O ticket virou um valor novo de TaxRule (sealed); o switch exaustivo obriga a tratar as duas regras.");
        say("Finance.dailyRevenue → %s · Marketing.email não depende de Fiscal", brl(Finance.dailyRevenue(orders)));
        Orders.Order ex = orders.stream().filter(o -> o.id().equals(EXAMPLE)).findFirst().orElseThrow();
        say("  %s", Fiscal.invoice(ex, Fiscal.FISCAL_482));
        say("  %s", Marketing.email(ex).body());

        section("O exagero: uma classe por método");
        Overkill.EmailFactory factory = new Overkill.EmailFactory();
        long same = orders.stream().filter(o -> factory.email(o).equals(Marketing.email(o))).count();
        int classes = Overkill.class.getDeclaredClasses().length;
        say("Overkill: %d classes para o mesmo e-mail; resultado igual em %d de %d pedidos.", classes, same, orders.size());
        say("Pedido do marketing: \"mostre também o frete grátis que o cliente economizou\".");
        say("  Marketing.email: 1 função muda.");
        say("  Overkill: 2 classes novas (FreightSavingsCalculator, FreightSentenceBuilder), BodyAssembler e EmailFactory mudam.");
        say("💥 Todas as peças respondem ao mesmo ator e mudam juntas: separar não isolou mudança nenhuma, só a espalhou.");
        say("SRP pede uma razão para mudar por módulo, não um método por classe. O que muda junto fica junto.");
    }

    // ---------- apoio ----------

    record Totals(long tax, long revenue, long gateway, int wrongStored, int wrongEmails) { }

    static Totals runBefore(boolean afterTicket) {
        Database db = new Database();
        MailServer mail = new MailServer();
        List<OrderProcessor> ps = Sample.orders().stream()
                .map(r -> afterTicket ? new OrderProcessorV2(r, db, mail) : new OrderProcessor(r, db, mail)).toList();
        ps.forEach(OrderProcessor::process);
        long tax = ps.stream().mapToLong(OrderProcessor::taxCents).sum();
        long revenue = OrderProcessor.dailyRevenueCents(ps);
        long gateway = Sample.orders().stream().mapToLong(Sample::chargedByGateway).sum();
        int wrongStored = 0;
        for (Map<String, Object> row : db.rows("orders")) {
            if ((Long) row.get("total_cents") != Sample.chargedByGateway(find((String) row.get("id")))) {
                wrongStored++;
            }
        }
        int wrongEmails = 0;
        List<MailServer.Mail> sent = mail.sent();
        for (int i = 0; i < sent.size(); i++) {
            String ok = new OrderProcessor(Sample.orders().get(i), new Database(), new MailServer()).marketingEmail();
            if (!sent.get(i).body().equals(ok)) {
                wrongEmails++;
            }
        }
        return new Totals(tax, revenue, gateway, wrongStored, wrongEmails);
    }

    static int couponOrders() {
        return (int) Sample.orders().stream().filter(o -> o.lines().stream().anyMatch(l -> l.couponCents() > 0)).count();
    }

    static RawOrder find(String id) {
        return Sample.orders().stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow();
    }
}
