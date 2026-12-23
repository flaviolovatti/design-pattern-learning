package designpatterns.architecture.acl;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Listing;
import designpatterns.architecture.acl.after.Domain.Money;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.ErpTranslator;
import designpatterns.architecture.acl.after.ErpTranslator.ErpTranslationException;
import designpatterns.architecture.acl.after.LegacyBackend;
import designpatterns.architecture.acl.after.OrderBackend;
import designpatterns.architecture.acl.before.ActiveOrdersReport;
import designpatterns.architecture.acl.before.DeliveryEstimator;
import designpatterns.architecture.acl.before.OrderScreen;
import designpatterns.architecture.acl.modern.Acl;
import designpatterns.architecture.acl.modern.Acl.ErpOrder;
import designpatterns.architecture.acl.modern.Acl.Ok;
import designpatterns.architecture.acl.modern.Acl.Rejected;
import designpatterns.architecture.acl.modern.Acl.Translation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo da camada anticorrupção na frente de um ERP legado, em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/43-anti-corruption-layer.html.
 */
public class AclDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_leak();
        scenario2_translatorAndFacade();
        scenario3_hardCases();
        scenario4_modern();
    }

    static void scenario1_leak() {
        title("Cenário 1 — Antes: o modelo do ERP vaza para o sistema novo");
        LegacyErp erp = Sample.erp();
        LegacyBackend truth = new LegacyBackend(Sample.erp());
        OrderScreen screen = new OrderScreen(erp);

        section("Tela \"meu pedido\" nos 40 pedidos");
        int opened = 0, crashed = 0, storeAsOpen = 0;
        String firstCrash = null;
        for (int i = 1; i <= 40; i++) {
            String id = Sample.numped(i);
            try {
                screen.line(id);
                opened++;
                if (Sample.code(i).equals("08")) {
                    storeAsOpen++;
                }
            } catch (NumberFormatException e) {
                crashed++;
                if (firstCrash == null) {
                    firstCrash = id + " (VLRTOT " + erp.consulta(id).get("VLRTOT") + ")";
                }
            }
        }
        say("abriram: %d · 💥 NumberFormatException: %d, a primeira no %s", opened, crashed, firstCrash);
        say("💥 %d de 4 pedidos cancelados pela loja (\"08\") aparecem como \"em aberto\" na tela", storeAsOpen);

        section("Relatório de pedidos ativos");
        ActiveOrdersReport.Totals report = new ActiveOrdersReport(erp).active();
        int realCount = 0;
        long realCents = 0;
        for (int i = 1; i <= 40; i++) {
            Order o = truth.find(Sample.numped(i)).orElseThrow();
            if (o.status().active()) {
                realCount++;
                realCents += o.total().cents();
            }
        }
        say("relatório: %d ativos, %s · de verdade: %d ativos, %s", report.count(), brl(report.cents()), realCount, brl(realCents));
        say("💥 %s a mais: o relatório conhece o \"07\" e não o \"08\"", brl(report.cents() - realCents));

        section("Previsão de entrega (emissão + 7 dias)");
        DeliveryEstimator est = new DeliveryEstimator(erp);
        int wrong = 0;
        for (int i = 1; i <= 40; i++) {
            LocalDate real = ErpTranslator.date(erp.consulta(Sample.numped(i)).get("DTEMIS"));
            if (!est.issuedOn(Sample.numped(i)).equals(real)) {
                wrong++;
            }
        }
        say("000101: DTEMIS \"%s\" lido como %s; a emissão real foi %s",
                erp.consulta("000101").get("DTEMIS"), est.issuedOn("000101"), ErpTranslator.date(erp.consulta("000101").get("DTEMIS")));
        say("000131: DTEMIS \"%s\" lido como %s", erp.consulta("000131").get("DTEMIS"), est.issuedOn("000131"));
        say("💥 %d de 40 datas erradas, nenhum erro: yyMMdd e ddMMyy aceitam os mesmos dígitos", wrong);
        say("   (as 2 certas são 26/11 e 26/12, em que dia e ano coincidem)");

        section("O ERP cria o código \"09\" (bloqueado por fraude) no 000140");
        erp.altera("000140", "STATUS", "09");
        say("tela: %s", screen.line("000140"));
        ActiveOrdersReport.Totals after09 = new ActiveOrdersReport(erp).active();
        say("relatório: %d ativos (antes %d)", after09.count(), report.count());
        say("💥 Ninguém fica sabendo: o código novo cai no else da tela e no \"não é 07\" do relatório.");
        say("Três classes leem o registro do ERP e cada uma decide o que \"03\", \"07\", a vírgula e a data querem dizer.");
        say("O pedido do sistema novo tem os campos codigoErp, filial, statusErp, vlrtot e dtemis.");
    }

    static void scenario2_translatorAndFacade() {
        title("Cenário 2 — Depois: um tradutor e uma fachada na fronteira");
        section("O tradutor, testado sozinho");
        ErpTranslator t = new ErpTranslator();
        LegacyErp erp = Sample.erp();
        int translated = 0;
        for (Map<String, String> r : erp.todos()) {
            t.toDomain(r);
            translated++;
        }
        Order store = t.toDomain(erp.consulta("000107"));
        say("%d de 40 registros traduzidos; VLRTOT conferido com os itens em todos", translated);
        say("000107: STATUS \"08\" → %s, ativo? %s", store.status(), store.status().active());
        say("\"1.299,00\" → %d centavos · \"211126\" → %s · \"SP01-SKU121\" → %s",
                ErpTranslator.money("1.299,00").cents(), ErpTranslator.date("211126"), ErpTranslator.sku("SP01-SKU121"));
        Listing all = new LegacyBackend(Sample.erp()).all();
        say("relatório pelo ACL: %d ativos, %s; tela: %d de 40 pedidos abrem",
                activeCount(all), brl(activeCents(all)), all.orders().size());

        section("A fachada: o domínio pede, o ACL fala com o ERP");
        LegacyErp erp2 = Sample.erp();
        OrderBackend orders = new LegacyBackend(erp2);
        Order created = orders.create(new Customer("Ana Souza", "Rua das Flores, 120", "01310-100"),
                List.of(new Line("SKU105", 2, new Money(4_990)), new Line("SKU131", 1, new Money(129_900))), Sample.TODAY);
        Map<String, String> rec = erp2.consulta(created.id());
        say("create(...) → %s", created.summary());
        say("  no ERP: CLIENTE \"%s\"", rec.get("CLIENTE"));
        say("          ITENS \"%s\"", rec.get("ITENS"));
        say("          VLRTOT \"%s\" · DTEMIS \"%s\"", rec.get("VLRTOT"), rec.get("DTEMIS"));
        CancelResult byStore = orders.cancel("000101", CancelReason.STORE);
        say("cancel(000101, STORE) → %s · no ERP: STATUS \"%s\"", byStore.message(), erp2.consulta("000101").get("STATUS"));
        CancelResult shipped = orders.cancel("000105", CancelReason.CUSTOMER);
        say("cancel(000105, CUSTOMER) → ok? %s, \"%s\" (o ERP respondeu \"ERRO 14\")", shipped.ok(), shipped.message());
        say("O domínio só vê Order, Money, OrderStatus e LocalDate. Nenhuma classe fora do ACL sabe o que é \"08\".");
    }

    static void scenario3_hardCases() {
        title("Cenário 3 — Depois: o que o tradutor faz com o que não conhece");
        section("O ERP cria o código \"09\" (bloqueado por fraude) no 000140");
        LegacyErp erp = Sample.erp();
        erp.altera("000140", "STATUS", "09");
        ErpTranslator t = new ErpTranslator();
        try {
            for (Map<String, String> r : erp.todos()) {
                t.toDomain(r);
            }
        } catch (ErpTranslationException e) {
            say("uma exceção para a leitura inteira: o relatório não sai");
            say("   (%s)", e.getMessage());
        }
        LegacyBackend orders = new LegacyBackend(erp);
        Listing all = orders.all();
        say("com quarentena: relatório de %d ativos, %s; %d pedido de fora, com alerta:",
                activeCount(all), brl(activeCents(all)), all.skipped().size());
        all.skipped().forEach(x -> say("   ⚠ %s", x));
        say("tela: %s", screen(orders, "000140"));
        try {
            orders.cancel("000140", CancelReason.CUSTOMER);
        } catch (ErpTranslationException e) {
            say("cancel(000140) → ErpTranslationException: %s", e.getMessage());
        }
        say("O \"09\" para na fronteira, com o número do pedido, e os outros 39 seguem.");

        section("O operador digitou o valor à mão");
        say("%-12s %-32s %s", "VLRTOT", "LegacyErp.cents (tira . e ,)", "ErpTranslator.money");
        for (String v : List.of("1.299,00", "1299,00", "1.299", "12,5", "R$ 12,50")) {
            String naive;
            try {
                long c = LegacyErp.cents(v);
                naive = brl(c) + (v.matches(".*,\\d{2}") ? "" : "  💥 em silêncio");
            } catch (NumberFormatException e) {
                naive = "💥 NumberFormatException";
            }
            String strict;
            try {
                strict = ErpTranslator.money(v).toString();
            } catch (ErpTranslationException e) {
                strict = "recusado";
            }
            say("%-12s %-32s %s", "\"" + v + "\"", naive, strict);
        }
        LegacyErp typed = Sample.erp();
        typed.altera("000133", "VLRTOT", "1.299");
        try {
            t.toDomain(typed.consulta("000133"));
        } catch (ErpTranslationException e) {
            say("000133 → ErpTranslationException: %s", e.getMessage());
        }
        say("Conferir o formato e conferir com os itens são duas defesas: \"1.299\" não passa por nenhuma.");
    }

    /** A tela do sistema novo: o domínio decide o que mostrar quando o ACL não consegue ler. */
    private static String screen(OrderBackend orders, String id) {
        try {
            return orders.find(id).map(Order::summary).orElse(id + " · não encontrado");
        } catch (ErpTranslationException e) {
            return id + " · situação indisponível";
        }
    }

    private static int activeCount(Listing l) {
        return (int) l.orders().stream().filter(o -> o.status().active()).count();
    }

    private static long activeCents(Listing l) {
        return l.orders().stream().filter(o -> o.status().active()).mapToLong(o -> o.total().cents()).sum();
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: records, switch e um resultado selado");
        LegacyErp erp = Sample.erp();
        List<Translation> clean = erp.todos().stream().map(ErpOrder::of).map(Acl::translate).toList();
        long okCount = clean.stream().filter(x -> x instanceof Ok).count();
        say("%d de 40 traduzidos como Ok; 000107 → %s", okCount, ((Ok) clean.get(6)).order().status());

        erp.altera("000140", "STATUS", "09");
        erp.altera("000133", "VLRTOT", "1.299");
        int ok = 0, count = 0;
        long cents = 0;
        List<String> rejected = new ArrayList<>();
        for (Map<String, String> r : erp.todos()) {
            switch (Acl.translate(ErpOrder.of(r))) {
                case Ok(Acl.Order o) -> {
                    ok++;
                    if (o.active()) {
                        count++;
                        cents += o.total().cents();
                    }
                }
                case Rejected(String id, String reason) -> rejected.add(id + ": " + reason);
            }
        }
        say("com o \"09\" no 000140 e \"1.299\" no 000133: Ok %d · Rejected %d", ok, rejected.size());
        rejected.forEach(x -> say("   %s", x));
        say("relatório só com os Ok: %d ativos, %s", count, brl(cents));
        say("O switch sobre o selado é exaustivo: sem o caso Rejected, não compila. Não há exceção para alguém esquecer de pegar.");
    }
}
