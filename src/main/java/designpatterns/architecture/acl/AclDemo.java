package designpatterns.architecture.acl;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.acl.Sample.Feature;
import designpatterns.architecture.acl.Sample.Request;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.ErpTranslator;
import designpatterns.architecture.acl.after.ErpTranslator.ErpTranslationException;
import designpatterns.architecture.acl.after.LegacyBackend;
import designpatterns.architecture.acl.after.Migration;
import designpatterns.architecture.acl.after.NewBackend;
import designpatterns.architecture.acl.after.StranglerRouter;
import designpatterns.architecture.acl.after.StranglerRouter.Mode;
import designpatterns.architecture.acl.after.StranglerRouter.Stats;
import designpatterns.architecture.acl.before.ActiveOrdersReport;
import designpatterns.architecture.acl.before.BigBangCutover;
import designpatterns.architecture.acl.before.DeliveryEstimator;
import designpatterns.architecture.acl.before.OrderScreen;
import designpatterns.architecture.acl.modern.Acl;
import designpatterns.architecture.acl.modern.Acl.ErpOrder;
import designpatterns.architecture.acl.modern.Acl.UnknownErpCode;
import designpatterns.architecture.acl.modern.Routing;
import designpatterns.architecture.acl.modern.Routing.Comparison;
import designpatterns.architecture.acl.modern.Routing.Route;
import designpatterns.architecture.acl.modern.Routing.Rule;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Demo da camada anticorrupção e do Strangler Fig, saindo de um ERP legado em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/43-anti-corruption-layer.html.
 */
public class AclDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_leak();
        scenario2_bigBang();
        scenario3_aclAndStrangler();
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
        erp.mudaStatus("000140", "09");
        say("tela: %s", screen.line("000140"));
        ActiveOrdersReport.Totals after09 = new ActiveOrdersReport(erp).active();
        say("relatório: %d ativos (antes %d)", after09.count(), report.count());
        say("💥 Ninguém fica sabendo: o código novo cai no else da tela e no \"não é 07\" do relatório.");
        say("Três classes leem o registro do ERP e cada uma decide o que \"03\", \"07\", a vírgula e a data querem dizer.");
        say("O pedido do sistema novo tem os campos codigoErp, filial, statusErp, vlrtot e dtemis.");
    }

    static void scenario2_bigBang() {
        title("Cenário 2 — Antes: a virada de uma vez (big bang)");
        say("Sábado: migração v1, sistema novo v1, ERP desligado. Segunda: 200 requisições, todas no novo.");
        BigBangCutover.Tally t = BigBangCutover.run();
        say("consultas sem resposta (pedido de novembro não migrado): %d", t.notFound());
        say("consultas com o total errado, sem erro nenhum:          %d", t.wrongTotal());
        say("cancelamentos que falharam:                              %d", t.cancelFailed());
        say("💥 %d de %d requisições quebradas (%d%%), e não há para onde voltar: o ERP foi desligado.",
                t.broken(), t.requests(), t.broken() * 100 / t.requests());
        say("Três defeitos diferentes descobertos ao mesmo tempo, por clientes, no primeiro dia.");
    }

    static void scenario3_aclAndStrangler() {
        title("Cenário 3 — Depois: camada anticorrupção e migração por partes");
        section("O tradutor do ACL, testado sozinho");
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
        erp.mudaStatus("000140", "09");
        try {
            t.toDomain(erp.consulta("000140"));
        } catch (ErpTranslationException e) {
            say("\"09\" → ErpTranslationException: %s", e.getMessage());
        }
        LegacyBackend acl = new LegacyBackend(Sample.erp());
        int count = 0;
        long cents = 0;
        for (int i = 1; i <= 40; i++) {
            Order o = acl.find(Sample.numped(i)).orElseThrow();
            if (o.status().active()) {
                count++;
                cents += o.total().cents();
            }
        }
        say("relatório pelo ACL: %d ativos, %s; tela: 40 de 40 pedidos abrem", count, brl(cents));
        say("O domínio só vê Order, Money, OrderStatus e LocalDate. Nenhuma classe fora do ACL sabe o que é \"08\".");

        section("Strangler Fig: as mesmas 200 requisições, uma etapa por vez");
        say("%-44s %-7s %5s %7s %6s %9s %8s", "etapa", "modo", "% novo", "no novo", "erros", "diverg.", "faltam");
        stage("1 consulta em sombra, migração v1", Feature.CONSULTA, 1, false, false,
                r -> r.route(Feature.CONSULTA, Mode.SHADOW, 0));
        stage("2 consulta em sombra, migração v2", Feature.CONSULTA, 1, true, false,
                r -> r.route(Feature.CONSULTA, Mode.SHADOW, 0));
        stage("3 consulta 100% no novo", Feature.CONSULTA, 1, true, false,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100));
        stage("4 criação: canário 20% dos clientes", Feature.CRIACAO, 1, true, false,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100).route(Feature.CRIACAO, Mode.NEW, 20));
        stage("5 criação 100%", Feature.CRIACAO, 1, true, false,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100).route(Feature.CRIACAO, Mode.NEW, 100));
        stage("6 cancelamento: canário 20%, novo v1", Feature.CANCELAMENTO, 1, true, false,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100).route(Feature.CRIACAO, Mode.NEW, 100).route(Feature.CANCELAMENTO, Mode.NEW, 20));
        stage("7 cancelamento: canário 20%, novo v2", Feature.CANCELAMENTO, 2, true, false,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100).route(Feature.CRIACAO, Mode.NEW, 100).route(Feature.CANCELAMENTO, Mode.NEW, 20));
        stage("8 cancelamento 100%, ERP desligado", Feature.CANCELAMENTO, 2, true, true,
                r -> r.route(Feature.CONSULTA, Mode.NEW, 100).route(Feature.CRIACAO, Mode.NEW, 100).route(Feature.CANCELAMENTO, Mode.NEW, 100));
        long inCanary = java.util.stream.IntStream.range(0, 25)
                .filter(k -> StranglerRouter.bucket("cliente-" + k) < 20).count();
        say("O canário é por cliente: %d de 25 clientes (baldes 0 a 19), que fazem 30%% dos cancelamentos.", inCanary);
        say("Os defeitos do big bang aparecem um por vez, e cedo: a migração v1 na sombra (etapa 1),");
        say("sem nenhum cliente afetado; o cancelamento pela loja no canário (etapa 6), em 20%% dos clientes,");
        say("e a volta é mudar uma regra do roteador. Na etapa 8 o ERP já não recebe chamada nenhuma.");
    }

    private static void stage(String name, Feature feature, int newVersion, boolean migrationV2, boolean erpOff,
                              Function<StranglerRouter, StranglerRouter> config) {
        LegacyErp erp = Sample.erp();
        NewBackend fresh = new NewBackend(newVersion);
        if (migrationV2) {
            Migration.v2(erp, fresh);
        } else {
            Migration.v1(erp, fresh);
        }
        StranglerRouter router = config.apply(new StranglerRouter(erp, fresh));
        if (erpOff) {
            erp.desligar();
        }
        erp.resetCalls();
        for (Request r : Sample.requests()) {
            router.handle(r);
        }
        Stats s = router.stats(feature);
        String mode = name.contains("sombra") ? "sombra" : "novo";
        int pct = s.requests == 0 ? 0 : s.toNew * 100 / s.requests;
        say("%-44s %-7s %5d%% %7d %6d %9d %8d", name, mode, pct, s.toNew, s.errors, s.divergences, s.missingInNew);
        if (erpOff) {
            say("%-44s chamadas ao ERP no dia: %d", "", erp.calls());
        }
        if (s.errors + s.divergences + s.missingInNew > 0) {
            router.samples().stream().limit(2).forEach(x -> say("%-44s %s", "", x));
        }
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: tradução com switch, roteamento como dado e comparação selada");
        LegacyErp erp = Sample.erp();
        section("Tradução: records e um switch que não adivinha");
        List<Acl.Order> all = erp.todos().stream().map(ErpOrder::of).map(Acl::translate).toList();
        say("%d pedidos traduzidos; 000107 → %s", all.size(), all.get(6).status());
        erp.mudaStatus("000140", "09");
        try {
            Acl.translate(ErpOrder.of(erp.consulta("000140")));
        } catch (UnknownErpCode e) {
            say("000140 → UnknownErpCode: %s", e.getMessage());
        }
        say("O default lança: o \"09\" para na fronteira, com o nome do pedido, em vez de virar \"em aberto\".");

        section("Roteamento: regras em dados, uma Function<Request, Route>");
        List<Rule> rules = List.of(
                new Rule(Feature.CONSULTA, 0, 100, Route.NEW),
                new Rule(Feature.CRIACAO, 0, 100, Route.NEW),
                new Rule(Feature.CANCELAMENTO, 0, 20, Route.NEW));
        rules.forEach(r -> say("%-13s baldes %2d a %3d → %s", r.feature(), r.fromBucket(), r.toBucket() - 1, r.route()));
        Function<Request, Route> router = Routing.router(rules);
        long toNew = Sample.requests().stream().map(router).filter(x -> x == Route.NEW).count();
        long cancelToNew = Sample.requests().stream().filter(r -> r.feature() == Feature.CANCELAMENTO)
                .map(router).filter(x -> x == Route.NEW).count();
        say("das 200 requisições, %d vão para o novo; dos 40 cancelamentos, %d", toNew, cancelToNew);
        say("Virar a chave ou voltar atrás é trocar uma linha da lista, sem tocar em código de pedido.");

        section("Modo sombra: Same | Diverged | Missing");
        LegacyErp copy = Sample.erp();
        Map<String, Acl.Order> migrated = new java.util.LinkedHashMap<>();
        for (Map<String, String> r : copy.todos()) {
            ErpOrder e = ErpOrder.of(r);
            Acl.Order o = Acl.translate(e);
            if (!o.issuedOn().isBefore(Migration.V1_FROM)) {
                migrated.put(o.id(), Acl.migrateV1(e));
            }
        }
        int same = 0, missing = 0;
        Map<String, Integer> byField = new java.util.TreeMap<>();
        String example = null;
        for (Request r : Sample.requests()) {
            if (r.feature() != Feature.CONSULTA) {
                continue;
            }
            Acl.Order legacy = Acl.translate(ErpOrder.of(copy.consulta(r.orderId())));
            Comparison c = Routing.compare(legacy, java.util.Optional.ofNullable(migrated.get(r.orderId())));
            switch (c) {
                case Routing.Same s -> same++;
                case Routing.Missing m -> missing++;
                case Routing.Diverged d -> {
                    byField.merge(d.field(), 1, Integer::sum);
                    if (example == null) {
                        example = d.id() + ": " + d.field() + " " + d.legacy() + " × " + d.fresh();
                    }
                }
            }
        }
        say("120 consultas em sombra contra a migração v1: Same %d · Missing %d · Diverged %s", same, missing, byField);
        say("exemplo: %s", example);
        say("O switch sobre o selado é exaustivo: um quarto resultado (ex.: Timeout) não compila até ser tratado.");
    }
}
