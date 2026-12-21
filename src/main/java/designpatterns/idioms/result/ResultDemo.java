package designpatterns.idioms.result;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.idioms.result.after.CardPayments;
import designpatterns.idioms.result.before.CheckoutController;
import designpatterns.idioms.result.before.CheckoutService;
import designpatterns.idioms.result.before.OneClickCheckout;
import designpatterns.idioms.result.modern.Checkout;
import designpatterns.idioms.result.modern.CompileCheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo do Result (Either) com a finalização de compra em 4 cenários.
 * Acompanhe a saída junto com docs/idioms/40-result.html.
 */
public class ResultDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_exceptionsAsControlFlow();
        scenario2_firstErrorOnly();
        scenario3_after();
        scenario4_modern();
    }

    /** Exceções criadas para erros esperados nos cenários 1 e 2 (a de infraestrutura fica de fora). */
    static int expectedExceptions;
    static int frames;

    static int chain(Throwable e) {
        int n = 0;
        for (Throwable t = e; t != null; t = t.getCause()) {
            n++;
        }
        return n;
    }

    static void scenario1_exceptionsAsControlFlow() {
        title("Cenário 1 — Antes: exceção para tudo, e um catch (Exception) que decide a resposta");
        Inventory inv = Sample.inventory();
        CardGateway gw = new CardGateway();
        CheckoutController site = new CheckoutController(new CheckoutService(inv, gw));
        List<Response> panel = new ArrayList<>();

        section("A cliente com saldo insuficiente (cartão final 0002), teclado + mouse = " + brl(Sample.total(Sample.cart(Sample.GOOD_CARD).lines())));
        for (int i = 1; i <= 3; i++) {
            Response r = site.submit(Sample.cart(Sample.POOR_CARD));
            panel.add(r);
            expectedExceptions += chain(site.lastError());
            frames = site.framesToController();
            say("tentativa %d → %s", i, r);
        }
        say("💥 A mensagem manda tentar de novo, e ela tenta: %d cobranças no gateway, %d recusas.", gw.attempts(), gw.declines(Sample.POOR_CARD));
        say("💥 Depois da 3ª recusa o antifraude bloqueou o cartão: %s.", gw.blocked(Sample.POOR_CARD) ? "bloqueado" : "livre");
        say("💥 %d unidades presas no estoque: cada tentativa reservou teclado e mouse, e ninguém liberou.", inv.held());

        section("Um monitor esgotado e, depois, o banco de estoque fora do ar");
        Response out = site.submit(Sample.monitor());
        panel.add(out);
        expectedExceptions += chain(site.lastError());
        say("SKU-MON (0 em estoque) → %s", out);
        inv.setDown(true);
        Response infra = site.submit(Sample.cart(Sample.GOOD_CARD));
        panel.add(infra);
        inv.setDown(false);
        say("estoque fora do ar       → %s", infra);

        section("O painel de erros do dia");
        long s5 = panel.stream().filter(Response::serverError).count();
        say("%d respostas 500: 3 cartões recusados, 1 item esgotado e 1 falha de verdade.", s5);
        say("💥 O alerta de 5xx dispara por uma cliente sem saldo; a falha real se perde no meio, com a mesma mensagem.");

        section("A compra em 1 clique do app, com o mesmo cartão sem saldo");
        Inventory inv2 = Sample.inventory();
        OneClickCheckout app = new OneClickCheckout(inv2, new CardGateway());
        say("app → %s", app.buy(Sample.cart(Sample.POOR_CARD)));
        say("log: %s", app.lastWarning());
        say("💥 O catch (Exception) engoliu a recusa: o pedido fica parado e %d unidades ficam reservadas para sempre.", inv2.held());
    }

    static void scenario2_firstErrorOnly() {
        title("Cenário 2 — Antes: a validação para no primeiro erro");
        Inventory inv = Sample.inventory();
        CheckoutController site = new CheckoutController(new CheckoutService(inv, new CardGateway()));
        CheckoutRequest form = Sample.broken();
        say("o formulário chega com CEP \"0131-010\", número vazio e mouse com quantidade 0");
        int sends = 0;
        Response r;
        do {
            r = site.submit(form);
            sends++;
            say("envio %d → %s", sends, r);
            if (r.status() == 400) {
                expectedExceptions += chain(site.lastError());
                // a cliente corrige só o que a mensagem disse
                if (r.body().startsWith("CEP")) form = form.withCep("01310-100");
                else if (r.body().startsWith("o número")) form = form.withNumber("1000");
                else form = Sample.cart(Sample.GOOD_CARD).withCep(form.cep()).withNumber(form.number());
            }
        } while (r.status() == 400);
        say("💥 %d envios para 3 erros que já estavam no primeiro formulário.", sends);

        section("Quanto custa usar exceção para o esperado");
        say("exceções criadas para erros esperados nos cenários 1 e 2: %d", expectedExceptions);
        say("  3 recusas × 2 (a do SDK e a RuntimeException que a embrulha) + 1 esgotado + 3 de validação");
        say("cada uma copia a pilha de chamadas: aqui, %d frames entre o throw do SDK e o controller;", frames);
        say("num app com framework web, filtros e proxies, a pilha é bem mais funda.");
        say("O custo de CPU é o menor problema: o pior é que a exceção esconde o erro do tipo, e quem pega decide às cegas.");
    }

    static void scenario3_after() {
        title("Cenário 3 — Depois: Result<T, E> clássico, erro de negócio como valor");
        Inventory inv = Sample.inventory();
        CardGateway gw = new CardGateway();
        CardPayments payments = new CardPayments(gw);
        var site = new designpatterns.idioms.result.after.CheckoutController(
                new designpatterns.idioms.result.after.CheckoutService(inv, payments));
        List<Response> panel = new ArrayList<>();

        section("A mesma cliente, o mesmo cartão sem saldo");
        Response first = site.submit(Sample.cart(Sample.POOR_CARD));
        panel.add(first);
        say("tentativa 1          → %s", first);
        Response second = site.submit(Sample.cart(Sample.GOOD_CARD));
        panel.add(second);
        say("troca para final 1111 → %s", second);
        say("gateway: %d cobranças, %d recusa, cartão %s; estoque: %d unidades presas.",
                gw.attempts(), gw.declines(Sample.POOR_CARD), gw.blocked(Sample.POOR_CARD) ? "bloqueado" : "livre", inv.held());

        section("Esgotado e estoque fora do ar");
        Response out = site.submit(Sample.monitor());
        panel.add(out);
        say("SKU-MON              → %s", out);
        inv.setDown(true);
        Response infra = site.submit(Sample.cart(Sample.GOOD_CARD));
        panel.add(infra);
        inv.setDown(false);
        say("estoque fora do ar   → %s", infra);
        say("respostas 5xx: %d, a da falha real. 402 e 409 são respostas de negócio, com o que fazer.",
                panel.stream().filter(Response::serverError).count());

        section("O formulário com três problemas");
        Response f1 = site.submit(Sample.broken());
        say("envio 1 → %s", f1);
        Response f2 = site.submit(Sample.cart(Sample.GOOD_CARD));
        say("envio 2 → %s", f2);
        say("2 envios: a Validation acumula os problemas em vez de parar no primeiro.");
        say("exceções para erros esperados: %d, a do SDK do cartão, convertida em Result na borda (CardPayments).", payments.converted());
        say("O switch do controller sobre CheckoutError.Kind ainda precisa de default: um Kind novo não é avisado pelo compilador.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: Result selado, erros selados e switch sem default");
        Inventory inv = Sample.inventory();
        CardGateway gw = new CardGateway();
        Checkout.Service service = new Checkout.Service(inv, gw);
        record Case(String label, CheckoutRequest req) { }
        List<Case> cases = List.of(
                new Case("cartão sem saldo   ", Sample.cart(Sample.POOR_CARD)),
                new Case("cartão final 1111  ", Sample.cart(Sample.GOOD_CARD)),
                new Case("monitor esgotado   ", Sample.monitor()),
                new Case("formulário quebrado", Sample.broken()));
        for (Case c : cases) {
            Checkout.Result<Checkout.Order> result = service.checkout(c.req());
            say("%s → %-36s → %s", c.label(), Checkout.caseOf(result), Checkout.toHttp(result));
        }
        inv.setDown(true);
        say("%s → %-36s → %s", "estoque fora do ar ", "InfraException (não é Result)", Checkout.submit(service, Sample.cart(Sample.GOOD_CARD)));
        inv.setDown(false);
        say("estoque: %d unidades presas; exceções do SDK convertidas por Result.attempt: %d.", inv.held(), service.converted());

        section("Um erro novo: CouponExpired, e o switch do controller ainda sem o caso");
        CompileCheck.run().forEach(l -> say("%s", l));
        say("O build quebra antes do deploy. No clássico, o mesmo erro novo cairia no default, em produção.");
        say("O caderno já usava Results sob outros nomes: Saved | Conflict (24), Committed | RolledBack (29),");
        say("o Outcome do Service Layer (30) e Quoted | Unavailable (37).");
    }
}
