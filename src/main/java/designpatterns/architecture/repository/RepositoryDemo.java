package designpatterns.architecture.repository;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.repository.after.DbOrderRepository;
import designpatterns.architecture.repository.after.InMemoryOrderRepository;
import designpatterns.architecture.repository.after.Order;
import designpatterns.architecture.repository.after.OrderRepository;
import designpatterns.architecture.repository.after.RepositoryContract;
import designpatterns.architecture.repository.after.SupportService;
import designpatterns.architecture.repository.before.AccountPage;
import designpatterns.architecture.repository.before.ReportService;
import designpatterns.architecture.repository.modern.Orders;
import designpatterns.architecture.repository.modern.Orders.SaveResult;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Repository com o histórico de pedidos em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/24-repository.html.
 */
public class RepositoryDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_contract();
        scenario4_lostUpdate();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada serviço fala SQL e conhece as colunas");
        Database db = Seed.database();
        var report = new ReportService(db);
        var support = new designpatterns.architecture.repository.before.SupportService(db);
        var account = new AccountPage(db);
        long r0 = report.revenueCents();
        long p1004 = totalOf(db, "P-1004");
        say("faturamento inicial: %s", brl(r0));

        section("Tela \"meus pedidos\" da cliente-7");
        db.resetStats();
        List<String> lines = account.lines(Seed.CUSTOMER);
        lines.stream().limit(3).forEach(l -> say("  %s", l));
        say("  ... %d pedidos", lines.size());
        say("💥 %d consultas: 1 para os pedidos e 1 por pedido para os itens (N+1).", db.queries());

        section("O atendimento cancela P-1003 (ENVIADO) e P-1004 (PAGO)");
        say("P-1003 → %s", support.cancel("P-1003"));
        say("P-1004 → %s", support.cancel("P-1004"));
        say("💥 P-1003 já saiu para entrega e foi cancelado: a regra \"enviado não cancela\" mora no checkout, não no UPDATE.");
        long r1 = report.revenueCents();
        say("faturamento depois: %s (deveria ser %s)", brl(r1), brl(r0 - p1004));
        say("💥 O atendimento gravou \"cancelado\" e o relatório procura \"CANCELADO\": os dois cancelamentos continuam no faturamento.");
        say("Três classes (AccountPage, ReportService, SupportService) conhecem a tabela orders e o texto do status.");
        say("Testar qualquer uma delas exige um banco com as tabelas criadas e populadas.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: o agregado Order e um OrderRepository");
        Database db = Seed.database();
        OrderRepository repo = new DbOrderRepository(db);
        SupportService support = new SupportService(repo);
        long r0 = repo.revenueCents();
        long p1004 = repo.findById("P-1004").orElseThrow().totalCents();

        section("Tela \"meus pedidos\"");
        db.resetStats();
        List<Order> mine = repo.ordersOf(Seed.CUSTOMER);
        mine.stream().limit(3).forEach(o -> say("  %s · %s · %d item(ns)", o.id(), o.status(), o.items().size()));
        say("  ... %d pedidos em %d consultas:", mine.size(), db.queries());
        db.log().forEach(l -> say("    %s", l));

        section("Os mesmos cancelamentos");
        say("P-1003 → %s", support.cancel("P-1003"));
        say("P-1004 → %s", support.cancel("P-1004"));
        say("faturamento: %s → %s (−%s, só o P-1004)", brl(r0), brl(repo.revenueCents()), brl(p1004));
        say("O status só chega ao banco como Status.name(). A regra do enviado está em Order.cancel(),");
        say("e o SupportService não tem como contorná-la: ele não vê coluna nenhuma.");
    }

    static void scenario3_contract() {
        title("Cenário 3 — Duas implementações, um contrato, testes sem banco");
        List<RepositoryContract.Check> db = RepositoryContract.run(() -> new DbOrderRepository(new Database()));
        List<RepositoryContract.Check> mem = RepositoryContract.run(InMemoryOrderRepository::new);
        say("%-50s %-8s %s", "verificação", "banco", "memória");
        for (int i = 0; i < db.size(); i++) {
            say("%-50s %-8s %s", db.get(i).name(), db.get(i).ok() ? "✓" : "✗", mem.get(i).ok() ? "✓" : "✗");
        }
        say("Com o contrato verde nas duas, o teste do SupportService pode usar a de memória:");

        section("Teste do SupportService, sem banco");
        InMemoryOrderRepository repo = new InMemoryOrderRepository();
        repo.save(new Order("X-1", "teste", Order.Status.ENVIADO, List.of(new Order.Item("SKU-1", 1, 9_900)), "Rua A, 1"));
        SupportService support = new SupportService(repo);
        say("cancel(\"X-1\") num pedido ENVIADO → %s", support.cancel("X-1"));
        say("Nenhuma tabela, nenhuma linha, nenhum SQL: o teste fala só de pedidos.");
        say("A verificação \"mudar sem save não altera o guardado\" pega o erro clássico do repositório em memória:");
        say("devolver a própria instância guardada, e o teste passar sem o save que a produção precisa.");
    }

    static void scenario4_lostUpdate() {
        title("Cenário 4 — Moderno: records, versão e um save que pode dizer não");
        section("Clássico: dois atendentes no mesmo pedido");
        Database db = Seed.database();
        OrderRepository repo = new DbOrderRepository(db);
        Order a = repo.findById("P-1005").orElseThrow();   // atendente A abre o pedido
        Order b = repo.findById("P-1005").orElseThrow();   // atendente B abre o mesmo pedido
        b.cancel();
        repo.save(b);
        say("B cancela e salva         → banco: %s", repo.findById("P-1005").orElseThrow().status());
        a.changeAddress("Av. Paulista, 1000");             // a cópia de A ainda diz PAGO
        repo.save(a);
        Order now = repo.findById("P-1005").orElseThrow();
        say("A muda o endereço e salva → banco: %s, %s", now.status(), now.address());
        say("💥 Atualização perdida: o save de A regravou o status que leu (PAGO), e o cancelamento de B sumiu.");

        section("Moderno: o mesmo roteiro com versão");
        Database db2 = Seed.database();
        Orders.OrderRepository repo2 = new Orders.DbOrders(db2);
        Orders.Order a2 = repo2.findById("P-1005").orElseThrow();
        Orders.Order b2 = repo2.findById("P-1005").orElseThrow();
        say("A e B leem P-1005 na versão %d", a2.version());
        say("B cancela e salva         → %s", describe(repo2.save(b2.cancel())));
        say("A muda o endereço e salva → %s", describe(repo2.save(a2.withAddress("Av. Paulista, 1000"))));
        say("O UPDATE leva \"AND version = 1\"; o B já tinha levado a linha para a versão 2, então nada mudou.");

        section("Em conflito: reler e reaplicar a intenção");
        try {
            Orders.retrying(repo2, "P-1005", o -> o.withAddress("Av. Paulista, 1000"));
        } catch (IllegalStateException e) {
            say("retrying(...) relê a versão 2 e chama withAddress → %s", e.getMessage());
        }
        say("O certo aqui é avisar o atendente A, e não sobrescrever: o pedido foi cancelado enquanto ele editava.");
        say("O record imutável ajuda: cancel() e withAddress() devolvem um pedido novo com a versão lida,");
        say("e o resultado selado (Saved | Conflict) obriga quem chama save a tratar o conflito.");
    }

    private static String describe(SaveResult r) {
        return switch (r) {
            case SaveResult.Saved(var o) -> "Saved, versão " + o.version() + " (" + o.status() + ", " + o.address() + ")";
            case SaveResult.Conflict(var id, var expected, var actual) ->
                    "Conflict: " + id + " esperava a versão " + expected + ", está na " + actual;
        };
    }

    private static long totalOf(Database db, String id) {
        return db.select("orders", "id", r -> r.get("id").equals(id)).stream()
                .mapToLong(r -> (Long) r.get("total_cents")).sum();
    }
}
