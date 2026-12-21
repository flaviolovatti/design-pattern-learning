package designpatterns.idioms.nullobject;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.idioms.nullobject.Sample.CustomerData;
import designpatterns.idioms.nullobject.Sample.OrderData;
import designpatterns.idioms.nullobject.after.LenientStore;
import designpatterns.idioms.nullobject.after.Metrics;
import designpatterns.idioms.nullobject.before.Model;
import designpatterns.idioms.nullobject.modern.Shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Demo do Null Object no checkout da loja em 4 cenários.
 * Acompanhe a saída junto com docs/idioms/39-null-object.html.
 */
public class NullObjectDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_wrongUse();
        scenario4_modern();
    }

    /** Resultado de rodar um caminho sobre vários pedidos. */
    record Run(List<Closed> closed, int refused, int npe, String firstNpe) {
        long total() { return closed.stream().mapToLong(Closed::totalCents).sum(); }
        long points() { return closed.stream().mapToLong(Closed::points).sum(); }
        long freightZero() { return closed.stream().filter(c -> c.freightCents() == 0).count(); }
    }

    static Run run(List<OrderData> orders, Function<OrderData, Closed> path) {
        List<Closed> out = new ArrayList<>();
        int refused = 0, npe = 0;
        String first = null;
        for (OrderData o : orders) {
            try {
                out.add(path.apply(o));
            } catch (NullPointerException e) {
                npe++;
                if (first == null) {
                    first = o.id() + " (" + o.customerId() + ")";
                }
            } catch (IllegalStateException e) {
                refused++;
            }
        }
        return new Run(out, refused, npe, first);
    }

    /** Um de cada: cliente na fidelidade, fora dela, visitante e cupom. */
    static final List<String> SHOWN = List.of("P-4001", "P-4003", "P-4004", "P-4005");

    static List<OrderData> rebuys() {
        return Sample.orders().stream().filter(o -> o.customerId() != null).toList();
    }

    static List<String> customerIds() {
        return Sample.customers().stream().map(CustomerData::id).toList();
    }

    static int members() {
        return (int) Sample.customers().stream().filter(CustomerData::member).count();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: null para tudo o que pode faltar");
        int checks = designpatterns.idioms.nullobject.before.Checkout.NULL_CHECKS
                + designpatterns.idioms.nullobject.before.Receipt.NULL_CHECKS
                + designpatterns.idioms.nullobject.before.ExpressCheckout.NULL_CHECKS
                + designpatterns.idioms.nullobject.before.LoyaltyEmailJob.NULL_CHECKS;
        say("%d checagens de null em 4 classes (Checkout 5, Receipt 4, ExpressCheckout 2, LoyaltyEmailJob 1).", checks);

        section("Checkout do site: 200 pedidos");
        Model.Store store = new Model.Store();
        var checkout = new designpatterns.idioms.nullobject.before.Checkout(store, new Model.Metrics());
        Run site = run(Sample.orders(), checkout::close);
        say("fechados: %d · recusados: %d (AM, sem transportadora) · NPE: %d", site.closed().size(), site.refused(), site.npe());
        say("faturado: %s · pontos creditados: %d", brl(site.total()), site.points());
        site.closed().stream().filter(c -> SHOWN.contains(c.id())).forEach(c -> say("  %s  %s", c.id(), c.receipt()));
        say("Está certo. Cada ausência tem o seu if, e todos foram lembrados.");

        section("Recompra em 1 clique (app): os 150 pedidos de cliente logado");
        var express = new designpatterns.idioms.nullobject.before.ExpressCheckout(new Model.Store());
        List<OrderData> rebuys = rebuys();
        Run app = run(rebuys, express::rebuy);
        say("fechados: %d · recusados: %d · 💥 NullPointerException: %d (%d%% das recompras)",
                app.closed().size(), app.refused(), app.npe(), Math.round(100.0 * app.npe() / rebuys.size()));
        say("💥 primeiro: %s — c.loyalty().pointsFor(total), cliente fora do programa de fidelidade.", app.firstNpe());
        say("O app copiou o checkout e lembrou de 2 dos 3 checks: o do cupom e o da transportadora.");

        section("E-mail mensal da fidelidade: os 37 clientes");
        List<String> mails = new designpatterns.idioms.nullobject.before.LoyaltyEmailJob(new Model.Store()).run(customerIds());
        long invites = mails.stream().filter(m -> m.contains("convite")).count();
        say("convites: %d · saldos: %d", invites, mails.size() - invites);
        say("💥 %d dos %d convites foram para quem já participa: o find leve devolve loyalty null, que aqui quer dizer",
                members(), invites);
        say("   \"não carregado\", e o job leu como \"não participa\". O mesmo null com dois significados.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: objetos nulos para as ausências legítimas");
        say("0 checagens de null nos chamadores: Coupon.NONE, Customer.guest(), Loyalty.NONE, Metrics.NOOP.");

        section("Checkout do site: os mesmos 200 pedidos");
        var store = new designpatterns.idioms.nullobject.after.Store();
        Run site = run(Sample.orders(), new designpatterns.idioms.nullobject.after.Checkout(store, new Metrics.Counter())::close);
        Run before = run(Sample.orders(), new designpatterns.idioms.nullobject.before.Checkout(new Model.Store(), null)::close);
        say("fechados: %d · recusados: %d · faturado: %s · pontos: %d", site.closed().size(), site.refused(), brl(site.total()), site.points());
        say("igual ao antes, pedido a pedido: %s", site.closed().equals(before.closed()));
        site.closed().stream().filter(c -> SHOWN.contains(c.id())).forEach(c -> say("  %s  %s", c.id(), c.receipt()));

        section("Recompra em 1 clique: os mesmos 150 pedidos");
        Run app = run(rebuys(), new designpatterns.idioms.nullobject.after.ExpressCheckout(new designpatterns.idioms.nullobject.after.Store())::rebuy);
        say("fechados: %d · recusados: %d · NullPointerException: %d", app.closed().size(), app.refused(), app.npe());
        say("Quem não participa recebe Loyalty.NONE: 0 pontos e nenhuma linha no comprovante. Não há check para esquecer.");

        section("E-mail da fidelidade com o find leve");
        var s2 = new designpatterns.idioms.nullobject.after.Store();
        try {
            new designpatterns.idioms.nullobject.after.LoyaltyEmailJob(s2::findCustomerLight).run(customerIds());
        } catch (IllegalStateException e) {
            say("💥 no primeiro cliente: %s", e.getMessage());
        }
        say("\"Não carregado\" deixou de ser null: é o NOT_LOADED, que falha alto no teste, antes do e-mail sair.");
        List<String> mails = new designpatterns.idioms.nullobject.after.LoyaltyEmailJob(s2::findCustomer).run(customerIds());
        long invites = mails.stream().filter(m -> m.contains("convite")).count();
        say("com findCustomer: saldos %d · convites %d (os %d de fora do programa)", mails.size() - invites, invites, Sample.CUSTOMERS - members());

        section("Teste do checkout com Metrics.NOOP");
        var t = new designpatterns.idioms.nullobject.after.Checkout(new designpatterns.idioms.nullobject.after.Store(), Metrics.NOOP);
        say("%s", t.close(Sample.orders().get(0)).receipt());
        say("O teste não precisa de if (metrics != null) no código de produção para não contar nada.");
    }

    static void scenario3_wrongUse() {
        title("Cenário 3 — Uso errado: um objeto nulo que esconde um erro");
        section("LenientStore: região sem transportadora vira NoCarrier, frete R$ 0,00");
        Run lenient = run(Sample.orders(), new designpatterns.idioms.nullobject.after.Checkout(new LenientStore(), Metrics.NOOP)::close);
        long am = lenient.freightZero();
        say("fechados: %d · recusados: %d", lenient.closed().size(), lenient.refused());
        lenient.closed().stream().filter(c -> c.freightCents() == 0).limit(2).forEach(c -> say("  %s  frete %s  %s", c.id(), brl(c.freightCents()), c.receipt()));
        say("💥 %d pedidos para o AM aceitos com frete grátis. Courier avulso a %s cada: %s de prejuízo,",
                am, brl(Sample.MANUAL_SHIPPING_CENTS), brl(am * Sample.MANUAL_SHIPPING_CENTS));
        say("   e nenhum alerta: o checkout não tinha mais como saber que algo faltou.");

        section("Store: a mesma ausência falha alto");
        Run strict = run(Sample.orders(), new designpatterns.idioms.nullobject.after.Checkout(new designpatterns.idioms.nullobject.after.Store(), Metrics.NOOP)::close);
        try {
            new designpatterns.idioms.nullobject.after.Store().carrierFor("AM");
        } catch (IllegalStateException e) {
            say("carrierFor(\"AM\") → %s", e.getMessage());
        }
        say("fechados: %d · recusados: %d, e o cliente vê o motivo na tela.", strict.closed().size(), strict.refused());

        section("A regra");
        say("%-30s %-28s %s", "ausência", "comportamento neutro?", "forma");
        say("%-30s %-28s %s", "pedido sem cupom", "sim: desconto zero", "Coupon.NONE");
        say("%-30s %-28s %s", "cliente fora da fidelidade", "sim: zero pontos", "Loyalty.NONE");
        say("%-30s %-28s %s", "métrica num teste", "sim: não contar", "Metrics.NOOP");
        say("%-30s %-28s %s", "fidelidade não carregada", "não: é bug de quem chamou", "NOT_LOADED, que lança");
        say("%-30s %-28s %s", "região sem transportadora", "não: não existe frete zero", "exceção, ou Result (40)");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: o caso vazio como record, Optional no retorno, lambda que não faz nada");
        var shop = new Shop.Store();
        Run modern = run(Sample.orders(), new Shop.Checkout(shop, Shop.NOOP)::close);
        Run classic = run(Sample.orders(), new designpatterns.idioms.nullobject.after.Checkout(new designpatterns.idioms.nullobject.after.Store(), Metrics.NOOP)::close);
        say("fechados: %d · recusados: %d · faturado: %s · pontos: %d", modern.closed().size(), modern.refused(), brl(modern.total()), modern.points());
        say("igual ao clássico, pedido a pedido: %s", modern.closed().equals(classic.closed()));
        modern.closed().stream().filter(c -> SHOWN.contains(c.id())).forEach(c -> say("  %s  %s", c.id(), c.receipt()));

        section("O caso vazio no switch");
        for (Shop.Discount d : List.of(Shop.NO_DISCOUNT, new Shop.Percent("DEZ", 10), new Shop.Fixed("VINTE", 2_000))) {
            say("%-30s → desconto em R$ 150,00: %s", d, brl(Shop.discountCents(d, 15_000)));
        }
        say("Tire o 'case None' e o switch não compila: a ausência é um caso que alguém precisa decidir.");

        section("Optional onde a resposta pode não existir");
        say("store.customer(null)   → %s → membership: %s", shop.customer(null),
                shop.customer(null).map(Shop.Customer::membership).orElse(Shop.NON_MEMBER));
        say("store.rate(\"AM\")       → %s → orElseThrow: recusado com motivo", shop.rate("AM"));
        say("Optional só no retorno: como campo ou parâmetro, ele vira um terceiro estado (null, vazio, presente).");

        section("null × Null Object × Optional × caso selado");
        say("%-14s %-30s %-28s %s", "forma", "quem decide o que fazer", "esquecer é possível?", "bom para");
        say("%-14s %-30s %-28s %s", "null", "cada chamador, com um if", "sim, e explode depois", "nada (no domínio)");
        say("%-14s %-30s %-28s %s", "Null Object", "o objeto, uma vez", "não: não há o que lembrar", "ausência com neutro");
        say("%-14s %-30s %-28s %s", "Optional", "o chamador, no retorno", "não: o tipo avisa", "busca que pode falhar");
        say("%-14s %-30s %-28s %s", "caso selado", "o switch, de forma exaustiva", "não: não compila", "variantes do domínio");
    }
}
