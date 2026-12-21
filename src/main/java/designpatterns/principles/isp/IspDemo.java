package designpatterns.principles.isp;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.principles.isp.Probe.Kind;
import designpatterns.principles.isp.after.AdsManager;
import designpatterns.principles.isp.after.CatalogPublisher;
import designpatterns.principles.isp.after.FakeOrderSource;
import designpatterns.principles.isp.after.OrderSource;
import designpatterns.principles.isp.after.PayoutSource;
import designpatterns.principles.isp.after.QuestionInbox;
import designpatterns.principles.isp.after.ReturnsHandler;
import designpatterns.principles.isp.after.StockSync;
import designpatterns.principles.isp.after.Wiring;
import designpatterns.principles.isp.before.FakeMarketplace;
import designpatterns.principles.isp.before.FeiraLocalIntegration;
import designpatterns.principles.isp.before.MarketplaceIntegration;
import designpatterns.principles.isp.before.MegaMarketIntegration;
import designpatterns.principles.isp.before.OrderImportJob;
import designpatterns.principles.isp.before.ReturnsJob;
import designpatterns.principles.isp.before.VitrineIntegration;
import designpatterns.principles.isp.modern.Channels;
import designpatterns.principles.isp.modern.Channels.Channel;
import designpatterns.principles.isp.modern.Channels.Orders;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Demo do ISP com as integrações de marketplace em 4 cenários.
 * Acompanhe a saída junto com docs/principles/36-isp.html.
 */
public class IspDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_fatInterface();
        scenario2_costOfChange();
        scenario3_roles();
        scenario4_modern();
    }

    static void scenario1_fatInterface() {
        title("Cenário 1 — Antes: uma interface de 13 métodos para três canais");
        section("A sonda chama os 13 métodos em cada canal");
        say("%-24s %5s %11s %6s", "canal", "real", "silencioso", "lança");
        probeRow("MegaMarketIntegration", MegaMarketIntegration::new);
        probeRow("FeiraLocalIntegration", FeiraLocalIntegration::new);
        probeRow("VitrineIntegration", VitrineIntegration::new);
        say("Silencioso = voltou sem falar com o marketplace. A FeiraLocal tem 5 métodos assim, entre eles");
        say("processReturn (vazio) e payoutCents (devolve 0: o financeiro vê R$ 0,00 de repasse).");

        section("O job noturno de devoluções, nos canais na ordem em que foram integrados");
        MarketplaceApi feiraApi = Sample.feira(), vitrineApi = Sample.vitrine(), megaApi = Sample.mega();
        Backoffice bo = new Backoffice();
        List<MarketplaceIntegration> channels = List.of(new FeiraLocalIntegration(feiraApi),
                new VitrineIntegration(vitrineApi), new MegaMarketIntegration(megaApi));
        try {
            new ReturnsJob(bo).run(channels);
            say("job terminou");
        } catch (UnsupportedOperationException e) {
            say("💥 Vitrine.pendingReturns() → UnsupportedOperationException: %s. O job parou.", e.getMessage());
        }
        long feiraCents = sum(feiraApi.openClaims());
        say("FeiraLocal: %d devoluções marcadas como estornadas no backoffice (%s)", bo.markedRefunded().size(), brl(bo.markedCents()));
        say("💥 estornos de verdade na FeiraLocal: %d; as %d reclamações continuam abertas lá (%s)",
                feiraApi.refunded().size(), feiraApi.openClaims().size(), brl(feiraCents));
        say("💥 MegaMarket: %d devoluções (%s) nem foram lidas; ficam para a noite seguinte, que vai parar no mesmo lugar",
                megaApi.openClaims().size(), brl(sum(megaApi.openClaims())));
        say("O processReturn vazio da FeiraLocal compila, passa e mente: o backoffice diz que estornou.");
    }

    static void scenario2_costOfChange() {
        title("Cenário 2 — Antes: o fake de 13 métodos e o syncAds que muda quatro classes");
        section("Teste do OrderImportJob com o FakeMarketplace");
        FakeMarketplace fake = new FakeMarketplace(List.of(new MarketOrder("T-1", "teste", 1_000), new MarketOrder("T-2", "teste", 2_000)));
        int n = new OrderImportJob().run(fake);
        int total = MarketplaceIntegration.class.getMethods().length;
        say("o job importou %d pedidos e usou %d métodos: %s", n, fake.used().size(), String.join(", ", fake.used()));
        say("💥 o fake implementa %d: %d deles lançam \"o teste não usa\" e só existem para compilar", total, total - fake.used().size());

        section("O marketing pede syncAds(...) para sincronizar os anúncios da MegaMarket");
        record Impl(String name, Function<MarketplaceApi, ?> factory) { }
        List<Impl> impls = List.of(new Impl("MegaMarketIntegration", MegaMarketIntegration::new),
                new Impl("FeiraLocalIntegration", FeiraLocalIntegration::new),
                new Impl("VitrineIntegration", VitrineIntegration::new),
                new Impl("FakeMarketplace", api -> new FakeMarketplace(List.of())));
        long stubs = 0;
        for (Impl i : impls) {
            List<Probe.Result> r = Probe.run(MarketplaceIntegration.class, i.factory());
            long s = r.size() - Probe.count(r, Kind.REAL);
            if (i.name().equals("FakeMarketplace")) {
                s = Probe.count(r, Kind.THROWS);
            }
            stubs += s;
            say("  %-22s precisa ganhar syncAds (hoje com %2d métodos que não fazem nada de útil)", i.name(), s);
        }
        say("quem usa syncAds: 1 classe (o painel de anúncios). Quem muda: %d classes.", impls.size());
        say("💥 stubs no código: %d hoje, %d depois do syncAds (+3: FeiraLocal, Vitrine e o fake)", stubs, stubs + 3);
        say("E o job de estoque, que só chama syncStock, é recompilado e reimplantado junto.");
    }

    static void scenario3_roles() {
        title("Cenário 3 — Depois: uma interface por papel");
        section("Quem implementa o quê");
        List<Class<?>> roles = List.of(CatalogPublisher.class, StockSync.class, OrderSource.class, ReturnsHandler.class,
                QuestionInbox.class, AdsManager.class, PayoutSource.class);
        MarketplaceApi feiraApi = Sample.feira(), vitrineApi = Sample.vitrine(), megaApi = Sample.mega();
        Wiring w = new Wiring(megaApi, feiraApi, vitrineApi);
        say("%-12s %s", "", roles.stream().map(r -> String.format("%-10s", shortName(r))).collect(Collectors.joining()));
        for (Object c : w.all()) {
            StringBuilder sb = new StringBuilder();
            int methods = 0;
            for (Class<?> r : roles) {
                boolean has = r.isInstance(c);
                if (has) methods += r.getMethods().length;
                sb.append(String.format("%-10s", has ? "✓" : "·"));
            }
            say("%-12s %s%2d métodos", c.getClass().getSimpleName(), sb, methods);
        }
        long stubs = 0;
        for (Object c : w.all()) {
            for (Class<?> r : roles) {
                if (r.isInstance(c)) {
                    stubs += countNotReal(r, c);
                }
            }
        }
        say("stubs: %d. Cada canal implementa só o que o marketplace faz.", stubs);

        section("O mesmo job de devoluções, montado pelo Wiring");
        w.returnsJob().run(w.returnsHandlers());
        say("MegaMarket: %d estornadas pela API (%s); o backoffice marcou %d (%s)",
                megaApi.refunded().size(), brl(sum(megaApi.refunded())), w.backoffice.markedRefunded().size(), brl(w.backoffice.markedCents()));
        say("canais fora do job: %s", String.join(", ", w.withoutReturns()));
        say("FeiraLocal: %d reclamações abertas (%s), e o backoffice não diz que estornou: o atendimento sabe que é no painel",
                feiraApi.openClaims().size(), brl(sum(feiraApi.openClaims())));
        say("List.of(feira, mega) como List<ReturnsHandler> não compila: o erro aparece na montagem, não às 3 da manhã.");

        section("Testes e mudanças");
        FakeOrderSource fake = new FakeOrderSource(List.of(new MarketOrder("T-1", "teste", 1_000), new MarketOrder("T-2", "teste", 2_000)));
        int n = new designpatterns.principles.isp.after.OrderImportJob().run(fake);
        say("fake do OrderImportJob: %d métodos (OrderSource), importou %d pedidos", OrderSource.class.getMethods().length, n);
        say("syncAds entra em AdsManager: mudam 2 classes (MegaMarket e FakeAdsManager), 0 stubs novos");
        int calls = new designpatterns.principles.isp.after.StockJob().run(w.stockSyncs(), java.util.Map.of("SKU-1", 4, "SKU-2", 0));
        say("job de estoque: %d chamadas em FeiraLocal e MegaMarket; depende de StockSync (1 método) e nem é recompilado", calls);
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: capacidades seladas, records de funções e fakes de uma linha");
        MarketplaceApi feiraApi = Sample.feira(), vitrineApi = Sample.vitrine(), megaApi = Sample.mega();
        List<Channel> channels = List.of(Channels.feiraLocal(feiraApi), Channels.vitrine(vitrineApi), Channels.megaMarket(megaApi));

        section("Cada canal é a lista do que ele faz");
        for (Channel c : channels) {
            say("%-11s %s", c.name(), c.capabilities().stream().map(Channels::describe).collect(Collectors.joining(" · ")));
        }

        section("Job de devoluções com pattern matching em Returns(pending, refund)");
        Backoffice bo = new Backoffice();
        int refunded = Channels.runReturns(channels, bo);
        say("%d estornadas na MegaMarket (%s), %d marcadas; FeiraLocal e Vitrine não têm Returns e não entram",
                megaApi.refunded().size(), brl(sum(megaApi.refunded())), refunded);

        section("Fake de pedidos com lambdas, sem classe");
        List<String> confirmed = new ArrayList<>();
        Orders fake = new Orders(() -> List.of(new MarketOrder("T-1", "teste", 1_000), new MarketOrder("T-2", "teste", 2_000)),
                (id, tracking) -> confirmed.add(id), id -> { });
        say("Channels.importOrders(fake) → %d pedidos, confirmados %s", Channels.importOrders(fake), confirmed);

        section("Quantas funções cada cliente enxerga");
        say("job de devoluções → Returns: %d · job de estoque → Stock: %d · importação → Orders: %d · painel → Ads: %d",
                Channels.functionsOf(Channels.Returns.class), Channels.functionsOf(Channels.Stock.class),
                Channels.functionsOf(Channels.Orders.class), Channels.functionsOf(Channels.Ads.class));
        say("Antes, cada um deles enxergava 13. Seis papéis e 11 funções na MegaMarket: agrupar por papel, não um record por função.");
        say("O switch de describe é exaustivo: um papel novo (perguntas, por exemplo) não compila até ser tratado.");
    }

    private static void probeRow(String name, Function<MarketplaceApi, MarketplaceIntegration> factory) {
        List<Probe.Result> r = Probe.run(MarketplaceIntegration.class, factory);
        say("%-24s %5d %11d %6d", name, Probe.count(r, Kind.REAL), Probe.count(r, Kind.SILENT), Probe.count(r, Kind.THROWS));
    }

    private static long countNotReal(Class<?> role, Object channel) {
        Function<MarketplaceApi, ?> factory = api -> switch (channel.getClass().getSimpleName()) {
            case "MegaMarket" -> new designpatterns.principles.isp.after.MegaMarket(api);
            case "FeiraLocal" -> new designpatterns.principles.isp.after.FeiraLocal(api);
            default -> new designpatterns.principles.isp.after.Vitrine(api);
        };
        List<Probe.Result> r = Probe.run(role, factory);
        return r.size() - Probe.count(r, Kind.REAL);
    }

    private static String shortName(Class<?> role) {
        return role.getSimpleName().replaceAll("(Publisher|Sync|Source|Handler|Inbox|Manager)$", "");
    }

    private static long sum(List<ReturnRequest> rs) {
        return rs.stream().mapToLong(ReturnRequest::amountCents).sum();
    }
}
