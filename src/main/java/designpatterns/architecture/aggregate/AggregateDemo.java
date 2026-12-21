package designpatterns.architecture.aggregate;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.aggregate.after.CustomerId;
import designpatterns.architecture.aggregate.after.DomainException;
import designpatterns.architecture.aggregate.after.Inventory;
import designpatterns.architecture.aggregate.after.Money;
import designpatterns.architecture.aggregate.after.OrderApplicationService;
import designpatterns.architecture.aggregate.after.OrderEvent;
import designpatterns.architecture.aggregate.after.OrderId;
import designpatterns.architecture.aggregate.after.OrderPaidHandler;
import designpatterns.architecture.aggregate.after.OrderRepository;
import designpatterns.architecture.aggregate.after.ProductId;
import designpatterns.architecture.aggregate.before.BackofficeScreen;
import designpatterns.architecture.aggregate.before.CartService;
import designpatterns.architecture.aggregate.before.CheckoutService;
import designpatterns.architecture.aggregate.before.CouponService;
import designpatterns.architecture.aggregate.before.Customer;
import designpatterns.architecture.aggregate.before.OrderItem;
import designpatterns.architecture.aggregate.before.PaymentService;
import designpatterns.architecture.aggregate.before.ProductEntity;
import designpatterns.architecture.aggregate.before.StockService;
import designpatterns.architecture.aggregate.modern.Stock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Demo do Aggregate: o pedido P-2001 recebe sete comandos de lugares diferentes (cliente, tela de edição,
 * estoque, atendimento). O cenário 3 mostra o limite do agregado com 200 checkouts do mesmo produto.
 * Acompanhe a saída junto com docs/architecture/48-aggregate.html.
 */
public class AggregateDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_anemic();
        scenario2_aggregate();
        scenario3_boundaries();
        scenario4_modern();
    }

    // ------------------------------------------------------------------ cenário 1

    static void scenario1_anemic() {
        title("Cenário 1 — Antes: pedido anêmico, cada serviço mexe direto nos itens e no total");
        say("Pedido P-2001. CartService, CouponService, BackofficeScreen, StockService e PaymentService leem e");
        say("escrevem order.items e order.totalCents. Depois de cada comando, o auditor confere as 4 invariantes.");
        designpatterns.architecture.aggregate.before.Order o = new designpatterns.architecture.aggregate.before.Order();
        o.id = "P-2001";
        Map<String, ProductEntity> catalog = new HashMap<>();
        for (Product p : List.of(Product.FONE, Product.CABO, Product.CAPA)) {
            ProductEntity e = new ProductEntity();
            e.sku = p.sku();
            e.name = p.name();
            e.priceCents = p.priceCents();
            catalog.put(p.sku(), e);
        }
        CartService cart = new CartService();
        CouponService coupons = new CouponService();
        BackofficeScreen backoffice = new BackofficeScreen();
        StockService stock = new StockService();
        PaymentService payment = new PaymentService();

        Audit.Snapshot atPayment = null;
        int invalid = 0;
        TreeSet<String> broken = new TreeSet<>();
        int n = 0;
        for (Step s : Step.checkout()) {
            n++;
            String via = switch (s) {
                case Step.Add a -> {
                    cart.addItem(o, catalog.get(a.sku()), a.qty());
                    yield "CartService.addItem: soma o item e recalcula o total";
                }
                case Step.ApplyCoupon c -> coupons.apply(o, Coupon.of(c.code()))
                        ? "CouponService.apply: confere o mínimo agora e desconta do total"
                        : "CouponService.apply: recusado pelo mínimo";
                case Step.EditQuantity e -> {
                    backoffice.setQuantity(o, e.sku(), e.qty());
                    yield "BackofficeScreen: item.quantity = " + e.qty() + ", sem recalcular";
                }
                case Step.OutOfStock x -> {
                    stock.outOfStock(o, x.sku());
                    yield "StockService: items.removeIf(...), sem recalcular nem olhar o cupom";
                }
                case Step.Pay p -> {
                    payment.pay(o);
                    yield "PaymentService.pay: cobra o que está em totalCents";
                }
            };
            Audit.Snapshot snap = snapshot(o);
            if (s instanceof Step.Pay) {
                atPayment = snap;
            }
            List<String> v = Audit.check(snap, atPayment);
            say("%d. %-38s total gravado %s", n, s.label(), brl(o.totalCents));
            say("   %s", via);
            if (v.isEmpty()) {
                say("   ✓ invariantes ok");
            } else {
                invalid++;
                v.forEach(x -> {
                    say("   💥 %s", x);
                    broken.add(x.substring(0, 2));
                });
            }
            if (s instanceof Step.Pay) {
                say("   cobrado %s · pelas regras: %s (%s a menos)", brl(o.chargedCents), brl(snap.ruleTotal()),
                        brl(snap.ruleTotal() - o.chargedCents));
            }
        }
        section("Resultado");
        say("comandos que deixaram o pedido inválido: %d de %d", invalid, n);
        say("invariantes quebradas em algum momento: %s", String.join(", ", broken));
        say("o pedido no fim: %s · total gravado %s · cobrado %s", lines(snapshot(o)), brl(o.totalCents), brl(o.chargedCents));
        say("Repare no 7: o CartService recalculou e o I2 \"sarou\" sozinho. Quem garante a regra é o último serviço que passou.");
    }

    static Audit.Snapshot snapshot(designpatterns.architecture.aggregate.before.Order o) {
        List<Audit.Line> ls = new ArrayList<>();
        for (OrderItem i : o.items) {
            ls.add(new Audit.Line(i.product.name, i.quantity, i.product.priceCents));
        }
        return new Audit.Snapshot(o.status, ls, o.coupon, o.discountCents, o.totalCents, o.chargedCents);
    }

    static String lines(Audit.Snapshot s) {
        return String.join(", ", s.lines().stream().map(l -> l.qty() + "× " + l.name()).toList());
    }

    // ------------------------------------------------------------------ cenário 2

    static void scenario2_aggregate() {
        title("Cenário 2 — Depois: Order é a raiz do agregado e a única porta para mudar o pedido");
        say("O mesmo roteiro. Cada comando é uma transação: carrega o agregado, chama um método da raiz, grava.");
        Database db = new Database();
        OrderRepository repo = new OrderRepository(db);
        OrderApplicationService app = new OrderApplicationService(db, repo);
        OrderId id = new OrderId("P-2001");
        designpatterns.architecture.aggregate.after.Order created =
                new designpatterns.architecture.aggregate.after.Order(id, new CustomerId("C-7"));
        repo.save(created);

        Audit.Snapshot atPayment = null;
        int rejected = 0;
        int invalid = 0;
        int n = 0;
        for (Step s : Step.checkout()) {
            n++;
            String call = switch (s) {
                case Step.Add a -> "order.adicionarItem(" + a.sku() + ", " + a.qty() + ")";
                case Step.ApplyCoupon c -> "order.aplicarCupom(" + c.code() + ")";
                case Step.EditQuantity e -> "order.alterarQuantidade(" + e.sku() + ", " + e.qty() + ")";
                case Step.OutOfStock x -> "order.removerItem(" + x.sku() + ")";
                case Step.Pay p -> "order.pagar()";
            };
            List<OrderEvent> events;
            String result;
            try {
                events = switch (s) {
                    case Step.Add a -> app.adicionarItem(id, a.sku(), a.qty());
                    case Step.ApplyCoupon c -> app.aplicarCupom(id, c.code());
                    case Step.EditQuantity e -> app.alterarQuantidade(id, e.sku(), e.qty());
                    case Step.OutOfStock x -> app.removerPorFaltaDeEstoque(id, x.sku());
                    case Step.Pay p -> app.pagar(id);
                };
                result = "✓";
            } catch (DomainException e) {
                events = List.of();
                result = "✗ recusado: " + e.getMessage();
                rejected++;
            }
            designpatterns.architecture.aggregate.after.Order o = repo.load(id);
            Audit.Snapshot snap = snapshot(o);
            if (s instanceof Step.Pay && result.equals("✓")) {
                atPayment = snap;
            }
            List<String> v = Audit.check(snap, atPayment);
            if (!v.isEmpty()) {
                invalid++;
            }
            say("%d. %-38s total %s", n, s.label(), o.total());
            say("   %s %s", call, result);
            for (OrderEvent e : events) {
                switch (e) {
                    case OrderEvent.CouponRemoved r -> say("   evento CouponRemoved: cupom %s retirado (%s)", r.code(), r.reason());
                    case OrderEvent.OrderPaid p -> say("   evento OrderPaid: %s, %s", p.order(), p.total());
                    default -> say("   evento %s", e);
                }
            }
            say("   %s", v.isEmpty() ? "✓ invariantes ok" : "💥 " + String.join(" · ", v));
        }
        designpatterns.architecture.aggregate.after.Order o = repo.load(id);
        section("Resultado");
        say("comandos recusados: %d (o pedido continuou como estava) · comandos que deixaram o pedido inválido: %d", rejected, invalid);
        say("o pedido no fim: %s · status %s · total %s · cobrado %s · versão %d",
                lines(snapshot(o)), o.status(), o.total(), o.charged(), o.version());
        say("o total não é um campo: é subtotal() − desconto(), calculado na raiz a cada leitura.");

        section("Entity e Value Object");
        say("Money.of(19990).equals(Money.of(19990)) → %s: Money é valor, não tem identidade", Money.of(19_990).equals(Money.of(19_990)));
        designpatterns.architecture.aggregate.after.Order twinA =
                new designpatterns.architecture.aggregate.after.Order(new OrderId("P-2002"), new CustomerId("C-7"));
        designpatterns.architecture.aggregate.after.Order twinB =
                new designpatterns.architecture.aggregate.after.Order(new OrderId("P-2003"), new CustomerId("C-7"));
        twinA.adicionarItem(new ProductId("FONE"), "Fone", Money.of(19_990), 1);
        twinB.adicionarItem(new ProductId("FONE"), "Fone", Money.of(19_990), 1);
        say("P-2002 e P-2003 com o mesmo item: equals → %s. Order é entidade: vale a identidade", twinA.equals(twinB));
        try {
            o.linhas().add(null);
            say("💥 alguém de fora mexeu na lista de itens");
        } catch (UnsupportedOperationException e) {
            say("order.linhas().add(...) → UnsupportedOperationException: de fora, só a foto imutável");
        }
        say("OrderLine é package-private, e não existe OrderLineRepository: a linha só muda pela raiz.");
    }

    static Audit.Snapshot snapshot(designpatterns.architecture.aggregate.after.Order o) {
        List<Audit.Line> ls = o.linhas().stream()
                .map(l -> new Audit.Line(l.name(), l.quantity(), l.unitPrice().cents())).toList();
        return new Audit.Snapshot(o.status().name(), ls, o.coupon(), o.desconto().cents(), o.total().cents(), o.charged().cents());
    }

    // ------------------------------------------------------------------ cenário 3

    static final int BLACK_FRIDAY_ORDERS = 200;
    static final int FONE_IN_STOCK = 150;

    static void scenario3_boundaries() {
        title("Cenário 3 — O limite do agregado: 200 checkouts do mesmo Fone, 150 em estoque");

        section("Antes: o pedido segura o cliente e o produto por referência");
        Database db = new Database();
        ProductEntity fone = new ProductEntity();
        fone.sku = "FONE";
        fone.name = "Fone";
        fone.priceCents = Product.FONE.priceCents();
        fone.stock = FONE_IN_STOCK;
        for (int r = 1; r <= 40; r++) {
            fone.reviews.add("avaliação " + r);
        }
        CartService cart = new CartService();
        List<designpatterns.architecture.aggregate.before.Order> orders = new ArrayList<>();
        for (int i = 1; i <= BLACK_FRIDAY_ORDERS; i++) {
            Customer c = new Customer();
            c.id = "C-" + i;
            for (int h = 1; h <= 24; h++) {
                designpatterns.architecture.aggregate.before.Order past = new designpatterns.architecture.aggregate.before.Order();
                for (int k = 0; k < 3; k++) {
                    OrderItem it = new OrderItem();
                    it.product = fone;
                    it.quantity = 1;
                    past.items.add(it);
                }
                c.history.add(past);
            }
            designpatterns.architecture.aggregate.before.Order o = new designpatterns.architecture.aggregate.before.Order();
            o.id = "P-" + (3000 + i);
            o.customer = c;
            cart.addItem(o, fone, 1);
            orders.add(o);
        }
        designpatterns.architecture.aggregate.before.Order first = orders.get(0);
        say("abrir o P-3001 carrega o grafo: %d linhas (%s)", CheckoutService.rowsLoaded(first), CheckoutService.describeGraph(first));
        CheckoutService checkout = new CheckoutService();
        int paid = 0;
        for (designpatterns.architecture.aggregate.before.Order o : orders) {
            if (checkout.checkout(db, o)) {
                paid++;
            }
        }
        List<Database.Tx> txs = db.transactions("checkout");
        Database.Tx t1 = txs.get(0);
        say("uma transação de checkout trava %d linhas de 3 agregados: %s", t1.locks().size(), String.join(", ", t1.locks()));
        say("pagos %d · recusados na hora por falta de estoque %d (o cliente sabe no ato)", paid, BLACK_FRIDAY_ORDERS - paid);
        Database.Hot hot = Database.hottest(txs);
        say("%s é travada por %d de %d transações; com %d ms cada, a última espera %s (média %s)",
                hot.key(), hot.txs(), txs.size(), Database.LOCK_MS, seconds(hot.maxWaitMs()), seconds(hot.avgWaitMs()));

        section("Depois: o agregado é o pedido; cliente e produto entram por id");
        Database db2 = new Database();
        OrderRepository repo = new OrderRepository(db2);
        OrderApplicationService app = new OrderApplicationService(db2, repo);
        Map<ProductId, Inventory> inventories = new HashMap<>();
        inventories.put(new ProductId("FONE"), new Inventory(new ProductId("FONE"), FONE_IN_STOCK));
        OrderPaidHandler handler = new OrderPaidHandler(db2, app, inventories);
        List<OrderId> ids = new ArrayList<>();
        for (int i = 1; i <= BLACK_FRIDAY_ORDERS; i++) {
            OrderId id = new OrderId("P-" + (3000 + i));
            designpatterns.architecture.aggregate.after.Order o =
                    new designpatterns.architecture.aggregate.after.Order(id, new CustomerId("C-" + i));
            o.adicionarItem(new ProductId("FONE"), "Fone", Money.of(Product.FONE.priceCents()), 1);
            repo.save(o);
            ids.add(id);
        }
        List<OrderEvent.OrderPaid> queue = new ArrayList<>();
        for (OrderId id : ids) {
            for (OrderEvent e : app.pagar(id)) {
                if (e instanceof OrderEvent.OrderPaid p) {
                    queue.add(p);
                }
            }
        }
        List<Database.Tx> txs2 = db2.transactions("checkout");
        Database.Tx a1 = txs2.get(0);
        say("abrir o P-3001 carrega o agregado: %d linhas (o pedido e a sua linha)", a1.reads());
        say("uma transação de checkout trava %d linha: %s", a1.locks().size(), String.join(", ", a1.locks()));
        Database.Hot hot2 = Database.hottest(txs2);
        say("pagos %d · a linha mais disputada é travada por %d transação → espera %s", txs2.size(), hot2.txs(), seconds(hot2.maxWaitMs()));
        for (OrderEvent.OrderPaid e : queue) {
            handler.on(e);
        }
        List<Database.Tx> stockTxs = db2.transactions("estoque");
        say("depois, o consumidor processa %d OrderPaid, uma transação curta por evento, em fila:", queue.size());
        say("  estoque reserva %d · %d sem estoque → %d pedidos estornados (%d transações de estorno)",
                handler.reserved(), handler.refunded(), handler.refunded(), db2.transactions("estorno").size());
        say("  fidelidade: %d contas creditadas, cada uma na sua transação", handler.accountsCredited());
        say("  inventory/FONE passa por %d transações, uma depois da outra, fora do caminho do cliente", Database.hottest(stockTxs).txs());
        say("O preço: 50 clientes viram \"pago\" e recebem o estorno depois. No checkout de verdade, a reserva vem");
        say("antes da cobrança, como passo de uma Saga (capítulo 15 do caderno de system design).");
    }

    static String seconds(long ms) {
        return String.format("%.2f s", ms / 1000.0);
    }

    // ------------------------------------------------------------------ cenário 4

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: record imutável, decide → Accepted | Rejected, estado = dobra dos eventos");
        designpatterns.architecture.aggregate.modern.Order o = designpatterns.architecture.aggregate.modern.Order.open("P-2001");
        List<designpatterns.architecture.aggregate.modern.Order.Event> history = new ArrayList<>();
        List<designpatterns.architecture.aggregate.modern.Order> versions = new ArrayList<>(List.of(o));
        int n = 0;
        for (Step s : Step.checkout()) {
            n++;
            designpatterns.architecture.aggregate.modern.Order.Command c = switch (s) {
                case Step.Add a -> new designpatterns.architecture.aggregate.modern.Order.AddItem(Product.of(a.sku()), a.qty());
                case Step.ApplyCoupon cp -> new designpatterns.architecture.aggregate.modern.Order.ApplyCoupon(Coupon.of(cp.code()));
                case Step.EditQuantity e -> new designpatterns.architecture.aggregate.modern.Order.ChangeQuantity(e.sku(), e.qty());
                case Step.OutOfStock x -> new designpatterns.architecture.aggregate.modern.Order.RemoveItem(x.sku());
                case Step.Pay p -> new designpatterns.architecture.aggregate.modern.Order.Pay();
            };
            switch (o.decide(c)) {
                case designpatterns.architecture.aggregate.modern.Order.Accepted(var next, var events) -> {
                    say("%d. %-38s Accepted v%d → v%d · total %s", n, s.label(), o.version(), next.version(), brl(next.total()));
                    events.forEach(e -> say("   %s", e));
                    history.addAll(events);
                    o = next;
                    versions.add(o);
                }
                case designpatterns.architecture.aggregate.modern.Order.Rejected(var reason) ->
                        say("%d. %-38s Rejected: %s · continua v%d", n, s.label(), reason, o.version());
            }
        }
        section("Resultado");
        say("eventos aceitos: %d · versão final: v%d (a posição no fluxo de eventos) · status %s · cobrado %s",
                history.size(), o.version(), o.status(), brl(o.chargedCents()));
        designpatterns.architecture.aggregate.modern.Order replayed =
                designpatterns.architecture.aggregate.modern.Order.replay("P-2001", history);
        say("replay: dobrar os %d eventos a partir do pedido vazio dá o mesmo record → %s", history.size(), replayed.equals(o));
        designpatterns.architecture.aggregate.modern.Order v3 = versions.stream().filter(x -> x.version() == 3).findFirst().orElseThrow();
        say("o v3 continua de pé, ninguém o alterou: %d itens, cupom %s, total %s, %s",
                v3.lines().size(), v3.coupon().code(), brl(v3.total()), v3.status());

        section("Outro agregado reage ao OrderPaid, em outra transação");
        Stock fones = new Stock("FONE", 10);
        for (var e : history) {
            if (e instanceof designpatterns.architecture.aggregate.modern.Order.OrderPaid(var id, var total, var paidLines)) {
                for (var l : paidLines) {
                    switch (fones.reserve(l.qty())) {
                        case Stock.Reserved(var next) -> {
                            say("estoque de %s: reservou %d, restam %d", l.sku(), l.qty(), next.available());
                            fones = next;
                        }
                        case Stock.Insufficient(var missing) -> say("estoque de %s: faltam %d para o %s → o pedido recebe um estorno depois (compensação)",
                                l.sku(), missing, id);
                    }
                }
            }
        }
        say("O pedido não esperou pelo estoque, e o estoque não entrou na transação do pedido: cada agregado é a sua própria");
        say("fronteira de consistência. Entre eles, o acerto é eventual.");
    }
}
