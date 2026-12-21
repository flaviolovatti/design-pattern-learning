package designpatterns.concurrency.futures;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.concurrency.futures.Catalog.Call;
import designpatterns.concurrency.futures.Catalog.Trouble;
import designpatterns.concurrency.futures.after.AsyncProductPage;
import designpatterns.concurrency.futures.before.FutureProductPage;
import designpatterns.concurrency.futures.before.SequentialProductPage;
import designpatterns.concurrency.futures.modern.PageScope.PageFailed;
import designpatterns.concurrency.futures.modern.ProductPages;
import designpatterns.concurrency.futures.modern.ProductPages.ProductPage;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Demo de Future e CompletableFuture com a página de produto em 4 cenários.
 * As threads são reais, mas o tempo é simulado ({@link SimClock}): os números saem iguais em toda execução.
 * Acompanhe a saída junto com docs/concurrency/45-completable-future.html.
 */
public class FuturesDemo {

    /** Quanto a demo espera por uma página antes de desistir dela (o "timeout do load balancer"). */
    static final long WATCHDOG_MS = 2_000;

    static final java.util.Map<Trouble, String> SHORT = java.util.Map.of(
            Trouble.NONE, "tudo no ar", Trouble.REVIEWS_DOWN, "avaliações fora",
            Trouble.FREIGHT_HANGS, "frete travado", Trouble.STOCK_DOWN, "estoque fora");

    enum Design {
        SEQUENTIAL("antes: em sequência"),
        FUTURES("antes: Future.get()"),
        CF_ALL_OF("depois: só allOf"),
        CF("depois: CompletableFuture"),
        MODERN("moderno: escopo + virtuais");

        final String label;

        Design(String label) {
            this.label = label;
        }
    }

    /**
     * Uma execução da página.
     * @param answeredAt null quando a página não respondeu dentro do prazo da demo
     * @param wastedMs   trabalho depois da resposta; null quando sobrou chamada presa para sempre
     */
    record Run(Design design, Trouble trouble, Long answeredAt, String outcome, String page,
               List<Call> orphans, Long wastedMs) {

        String cell() {
            if (answeredAt == null) {
                return "travou";
            }
            String head = answeredAt + " " + outcome.split(" ")[0];
            return orphans.isEmpty() ? head : head + " · " + orphans.size() + " órfã" + (orphans.size() > 1 ? "s" : "");
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_blockingPages();
        scenario2_lostFailures();
        scenario3_after();
        scenario4_modern();
    }

    static void scenario1_blockingPages() {
        title("Cenário 1 — Antes: a página do " + Catalog.SKU + " chamando quatro serviços");
        say("preço %d ms · estoque %d ms · avaliações %d ms · frete %d ms; nenhuma chamada depende da outra.",
                Catalog.PRICE_MS, Catalog.STOCK_MS, Catalog.REVIEWS_MS, Catalog.FREIGHT_MS);

        section("Em sequência, tudo no ar");
        report(run(Design.SEQUENTIAL, Trouble.NONE));
        say("💥 %d ms é a soma das quatro: cada chamada espera a anterior sem precisar dela.",
                Catalog.PRICE_MS + Catalog.STOCK_MS + Catalog.REVIEWS_MS + Catalog.FREIGHT_MS);

        section("Num pool com Future.get(), tudo no ar");
        report(run(Design.FUTURES, Trouble.NONE));
        say("Em paralelo, a página leva o tempo da chamada mais lenta (frete, %d ms).", Catalog.FREIGHT_MS);

        section("Future.get() com o frete travado");
        report(run(Design.FUTURES, Trouble.FREIGHT_HANGS));
        say("💥 get() sem prazo: o frete nunca responde, e a página espera junto. Aos %d ms o balanceador desistiu.", WATCHDOG_MS);
        say("💥 E o frete nem é essencial: daria para mostrar \"frete a calcular\" e vender o notebook.");
    }

    static void scenario2_lostFailures() throws InterruptedException {
        title("Cenário 2 — Antes: uma falha derruba a página, a outra some sem deixar rastro");

        section("Future.get() com as avaliações fora do ar");
        report(run(Design.FUTURES, Trouble.REVIEWS_DOWN));
        say("💥 Avaliações são um enfeite, mas a ExecutionException delas vira um 500 na página inteira.");
        say("💥 E o frete segue rodando depois do 500: o pool trabalha para um cliente que já foi embora.");

        section("Future.get() com o estoque fora do ar");
        report(run(Design.FUTURES, Trouble.STOCK_DOWN));
        say("💥 O estoque falhou aos %d ms, mas get() na ordem só descobre aos %d ms, depois de esperar o preço.",
                Catalog.STOCK_DOWN_MS, Catalog.PRICE_MS);

        section("Fire-and-forget com a fila de eventos cheia");
        Analytics analytics = trackViews(false, 20);
        say("%d visualizações enviadas, %d falharam, %d linhas no log de erros.",
                analytics.attempts(), analytics.attempts(), analytics.errorLog().size());
        say("💥 runAsync guardou cada exceção num futuro que ninguém leu. O painel de analytics zerou e o log diz que está tudo bem.");
    }

    static void scenario3_after() throws InterruptedException {
        title("Cenário 3 — Depois: CompletableFuture com prazo, valor de reserva e falha rápida");
        say("Preço e estoque são obrigatórios; frete e avaliações têm prazo de %d ms e reserva (null → \"a calcular\").",
                AsyncProductPage.OPTIONAL_TIMEOUT_MS);

        section("Primeira tentativa, só com allOf: estoque fora do ar");
        report(run(Design.CF_ALL_OF, Trouble.STOCK_DOWN));
        say("💥 allOf (e thenCombine) só completa quando TODAS as partes terminam: o erro dos %d ms aparece aos %d ms.",
                Catalog.STOCK_DOWN_MS, Catalog.FREIGHT_MS);

        section("Falha rápida (whenComplete): estoque fora do ar");
        report(run(Design.CF, Trouble.STOCK_DOWN));
        say("A página responde o erro na hora certa, aos %d ms.", Catalog.STOCK_DOWN_MS);
        say("💥 Mas cancel(true) num CompletableFuture não interrompe ninguém: as três chamadas seguem até o fim.");

        section("Avaliações fora do ar");
        report(run(Design.CF, Trouble.REVIEWS_DOWN));
        say("exceptionally(e -> null) transformou a falha em \"avaliações indisponíveis\": a página vende.");

        section("Frete travado");
        report(run(Design.CF, Trouble.FREIGHT_HANGS));
        say("completeOnTimeout respondeu \"frete a calcular\" no prazo de %d ms.", AsyncProductPage.OPTIONAL_TIMEOUT_MS);
        say("💥 A chamada do frete continua presa numa thread do pool, para sempre. Mil páginas depois, o pool acabou.");

        section("Fire-and-forget com um observador no futuro");
        Analytics analytics = trackViews(true, 20);
        say("%d visualizações enviadas, %d linhas no log de erros. A primeira:", analytics.attempts(), analytics.errorLog().size());
        say("  %s", analytics.errorLog().get(0));
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: código bloqueante em threads virtuais, dentro de um escopo");
        say("Uma thread virtual por chamada, get() direto, e o bloco try-with-resources é dono de todas elas.");

        for (Trouble t : Trouble.values()) {
            section(t.label);
            report(run(Design.MODERN, t));
        }
        say("Nenhuma órfã em nenhum caso: falhou uma obrigatória, as irmãs são interrompidas; estourou o prazo, a opcional é cancelada.");

        section("Designs × defeitos (ms · desfecho · órfãs)");
        List<Design> designs = List.of(Design.SEQUENTIAL, Design.FUTURES, Design.CF, Design.MODERN);
        StringBuilder header = new StringBuilder(String.format("%-28s", ""));
        for (Trouble t : Trouble.values()) {
            header.append(String.format("%-25s", SHORT.get(t)));
        }
        say("%s", header.toString().stripTrailing());
        for (Design d : designs) {
            StringBuilder row = new StringBuilder(String.format("%-28s", d.label));
            for (Trouble t : Trouble.values()) {
                row.append(String.format("%-25s", run(d, t).cell()));
            }
            say("%s", row.toString().stripTrailing());
        }
    }

    // ---------- harness ----------

    static void report(Run r) {
        if (r.answeredAt() == null) {
            say("sem resposta em %d ms · %s", WATCHDOG_MS, r.outcome());
        } else {
            say("resposta em %d ms · %s", r.answeredAt(), r.outcome());
        }
        if (r.page() != null) {
            say("  %s", r.page());
        }
        if (r.answeredAt() == null) {
            say("chamada presa: %s", r.orphans().stream().map(Call::name).collect(Collectors.joining(", ")));
            return;
        }
        if (r.orphans().isEmpty()) {
            say("chamadas órfãs: nenhuma");
            return;
        }
        String list = r.orphans().stream()
                .map(c -> c.name() + (c.end() == null ? " (presa)" : " (até " + c.end() + " ms)"))
                .collect(Collectors.joining(", "));
        say("chamadas órfãs: %s", list);
        say("trabalho depois da resposta: %s", r.wastedMs() == null ? "∞ (nunca termina)" : r.wastedMs() + " ms");
    }

    static Run run(Design design, Trouble trouble) {
        SimClock clock = new SimClock();
        Catalog catalog = new Catalog(clock, trouble);
        SimPool pool = SimPool.platform(clock);
        clock.enter(false);                                 // a thread da demo também é participante do relógio
        try {
            return switch (design) {
                case SEQUENTIAL -> blocking(design, trouble, clock, catalog, pool,
                        () -> new SequentialProductPage(catalog).show(Catalog.SKU));
                case FUTURES -> blocking(design, trouble, clock, catalog, pool,
                        () -> new FutureProductPage(catalog, pool).show(Catalog.SKU));
                case MODERN -> blocking(design, trouble, clock, catalog, pool,
                        () -> ProductPages.show(catalog, Catalog.SKU, () -> SimPool.virtual(clock), clock::now));
                case CF_ALL_OF, CF -> async(design, trouble, clock, catalog, pool);
            };
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        } finally {
            pool.shutdownNow();                             // mata o que ficou preso para sempre
            clock.exit(false);
        }
    }

    /** A página roda numa thread própria; a demo espera até o prazo do balanceador. */
    static Run blocking(Design design, Trouble trouble, SimClock clock, Catalog catalog, SimPool pool,
                        Callable<Object> page) throws InterruptedException {
        AtomicReference<Object> result = new AtomicReference<>();
        AtomicBoolean finished = new AtomicBoolean();
        AtomicLong doneAt = new AtomicLong();
        clock.enter(false);
        Thread thread = Thread.ofPlatform().daemon().start(() -> {
            try {
                result.set(page.call());
            } catch (Exception e) {
                result.set(e);
            } finally {
                doneAt.set(clock.now());
                finished.set(true);
                clock.exit(false);
            }
        });
        if (!clock.awaitUntil(finished::get, WATCHDOG_MS)) {
            List<Call> stuck = catalog.runningAfter(WATCHDOG_MS);
            thread.interrupt();
            pool.shutdownNow();
            clock.awaitUntil(finished::get, SimClock.FOREVER);
            return new Run(design, trouble, null, "a página ficou esperando", null, stuck, null);
        }
        return settle(design, trouble, clock, catalog, doneAt.get(), result.get());
    }

    static Run async(Design design, Trouble trouble, SimClock clock, Catalog catalog, SimPool pool)
            throws InterruptedException {
        AsyncProductPage pages = new AsyncProductPage(catalog, pool, clock);
        CompletableFuture<ProductView> page = design == Design.CF_ALL_OF
                ? pages.showWaitingForAll(Catalog.SKU)
                : pages.show(Catalog.SKU);
        AtomicLong doneAt = new AtomicLong();
        // a demo espera o futuro derivado: assim o instante da resposta já está anotado quando ela acorda
        CompletableFuture<ProductView> timed = page.whenComplete((v, e) -> doneAt.set(clock.now()));
        if (!clock.join(timed, WATCHDOG_MS)) {
            return new Run(design, trouble, null, "a página ficou esperando", null, catalog.runningAfter(WATCHDOG_MS), null);
        }
        Object result;
        try {
            result = page.join();
        } catch (CompletionException | java.util.concurrent.CancellationException e) {
            result = e;
        }
        return settle(design, trouble, clock, catalog, doneAt.get(), result);
    }

    /** Depois da resposta: espera as chamadas que sobraram para medir o trabalho jogado fora. */
    static Run settle(Design design, Trouble trouble, SimClock clock, Catalog catalog, long answeredAt, Object result)
            throws InterruptedException {
        clock.drain();
        List<Call> orphans = catalog.runningAfter(answeredAt);
        Long wasted = clock.stuckTasks() > 0 ? null : clock.now() - answeredAt;
        return switch (result) {
            case ProductView v -> new Run(design, trouble, answeredAt,
                    v.degraded() ? "degradada" : "completa", v.toString(), orphans, wasted);
            case ProductPage p -> new Run(design, trouble, answeredAt,
                    p.degraded() ? "degradada" : "completa", p.toString(), orphans, wasted);
            case Throwable e -> new Run(design, trouble, answeredAt,
                    "erro 500 (" + root(e).getMessage() + ")", null, orphans, wasted);
            default -> throw new IllegalStateException("resultado inesperado: " + result);
        };
    }

    static Throwable root(Throwable e) {
        while ((e instanceof CompletionException || e instanceof ExecutionException || e instanceof PageFailed)
                && e.getCause() != null) {
            e = e.getCause();
        }
        return e;
    }

    static Analytics trackViews(boolean observed, int views) throws InterruptedException {
        SimClock clock = new SimClock();
        Analytics analytics = new Analytics();
        try (SimPool pool = SimPool.platform(clock)) {
            clock.enter(false);
            var before = new designpatterns.concurrency.futures.before.ViewTracking(analytics, pool);
            var after = new designpatterns.concurrency.futures.after.ViewTracking(analytics, pool);
            for (int i = 0; i < views; i++) {
                if (observed) {
                    after.trackView(Catalog.SKU);
                } else {
                    before.trackView(Catalog.SKU);
                }
            }
            clock.drain();
            clock.exit(false);
        }
        return analytics;
    }
}
