package designpatterns.architecture.unitofwork;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.unitofwork.Sample.Line;
import designpatterns.architecture.unitofwork.after.CheckoutService;
import designpatterns.architecture.unitofwork.after.Loader;
import designpatterns.architecture.unitofwork.after.LoyaltyAccount;
import designpatterns.architecture.unitofwork.after.Order;
import designpatterns.architecture.unitofwork.after.StockItem;
import designpatterns.architecture.unitofwork.after.UnitOfWork;
import designpatterns.architecture.unitofwork.before.MarketplaceImport;
import designpatterns.architecture.unitofwork.modern.Checkout;
import designpatterns.architecture.unitofwork.modern.Checkout.TxResult;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Unit of Work com o fechamento de um pedido em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/29-unit-of-work.html.
 */
public class UnitOfWorkDemo {

    private static final String C = Sample.CUSTOMER;
    private static final String P = Sample.ORDER;

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_tracking();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada repositório grava na hora");
        say("P-2001 da %s: %d itens, %s → %d pontos", C, Sample.LINES.size(), brl(Sample.total(Sample.LINES)), Sample.total(Sample.LINES) / 100);

        section("Sem falha");
        Database db = Sample.database();
        new designpatterns.architecture.unitofwork.before.CheckoutService(db, new Mailer()).close(C, P, Sample.LINES);
        printWrites(db);
        say("%d escritas, cada uma com o próprio commit. O pedido foi escrito 5 vezes: INSERT com total 0,", db.writes());
        say("um UPDATE de total por item e mais um para o status.");

        section("Com falha: o UPDATE de pontos estoura (lock wait timeout)");
        Database db2 = Sample.database();
        db2.failOn("loyalty");
        Mailer mailer = new Mailer();
        try {
            new designpatterns.architecture.unitofwork.before.CheckoutService(db2, mailer).close(C, P, Sample.LINES);
        } catch (DbException e) {
            say("exceção: %s", e.getMessage());
        }
        say("%d escritas tentadas, %d já gravadas e sem volta", db2.writes(), db2.writes() - 1);
        say("estado: %s", Sample.state(db2));
        say("%s", Sample.consistency(db2));
        say("💥 e-mail enviado: %s", mailer.sent());
        say("Alguém vai ter que achar o P-2001 à mão, creditar os pontos e apagar o carrinho.");

        section("A importação do marketplace grava os itens primeiro");
        Database db3 = Sample.database();
        try {
            new MarketplaceImport(db3).importOrder(C, P, Sample.LINES);
        } catch (DbException e) {
            say("💥 %s", e.getMessage());
        }
        say("A ordem das escritas é a ordem das chamadas: quem chama precisa saber que o pedido vem antes do item.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: a UnitOfWork junta tudo e grava no commit");
        section("Sem falha");
        Database db = Sample.database();
        int n = new CheckoutService(db, new Mailer()).close(C, P, Sample.LINES);
        printWrites(db);
        say("%d escritas numa transação (antes: 13). O pedido vai uma vez, já com total e status FECHADO.", n);
        say("estado: %s", Sample.state(db));

        section("Com falha: o mesmo UPDATE de pontos estoura");
        Database db2 = Sample.database();
        db2.failOn("loyalty");
        try {
            new CheckoutService(db2, new Mailer()).close(C, P, Sample.LINES);
        } catch (DbException e) {
            say("exceção: %s", e.getMessage());
        }
        printWrites(db2);
        say("estado: %s", Sample.state(db2));
        say("%s. O cliente pode tentar de novo: nada ficou pela metade.", Sample.consistency(db2));

        section("Itens registrados antes do pedido, como na importação");
        Database db3 = Sample.database();
        new CheckoutService(db3, new Mailer()).importItemsFirst(C, P, Sample.LINES);
        db3.log().stream().filter(l -> !l.startsWith("SELECT")).limit(3).forEach(l -> say("  %s", l));
        say("  ...");
        say("O commit ordena pelas chaves estrangeiras: orders antes de order_items, não importa a ordem do registro.");
    }

    static void scenario3_tracking() {
        title("Cenário 3 — Uma escrita por objeto, e o que a unidade não vê");
        Database db = Sample.database();
        UnitOfWork uow = new UnitOfWork(db);
        Loader load = new Loader(db, uow);
        Order order = new Order(P, C);
        uow.registerNew(order);
        for (Line l : Sample.LINES) {
            uow.registerNew(order.add(l));
            uow.registerDirty(order);
        }
        StockItem a = load.stock("SKU-1");
        a.take(1);
        StockItem b = load.stock("SKU-1");
        b.take(1);
        say("load.stock(\"SKU-1\") duas vezes → o mesmo objeto? %s (%d SELECT)", a == b,
                db.log().stream().filter(l -> l.startsWith("SELECT")).count());
        LoyaltyAccount byHand = new LoyaltyAccount(C, Sample.POINTS);
        byHand.credit(50);
        say("conta de pontos criada à mão, credit(50), sem registro");
        say("antes do commit: %s", uow.summary());
        int n = uow.commit();
        printWrites(db);
        say("%d escritas. O pedido entrou uma vez, com o total final, apesar dos 3 registerDirty.", n);
        say("SKU-1: 10 → %s numa escrita só, e ninguém chamou registerDirty: o snapshot mostrou a mudança.",
                db.peek("stock", "SKU-1").orElseThrow().get("qty"));
        say("💥 pontos no banco: %s. A conta criada à mão não passou pelo Loader nem por registerDirty:",
                db.peek("loyalty", C).orElseThrow().get("points"));
        say("a unidade não sabe que ela existe, e a mudança se perde em silêncio.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: mudanças como dados e efeitos depois do COMMIT");
        section("Clássico: o e-mail sai antes do commit");
        Database db = Sample.database();
        db.failOn("loyalty");
        Mailer mailer = new Mailer();
        try {
            new CheckoutService(db, mailer).closeAndNotify(C, P, Sample.LINES);
        } catch (DbException e) {
            say("exceção: %s → ROLLBACK", e.getMessage());
        }
        say("estado: %s", Sample.state(db));
        say("💥 e-mail enviado: %s, para um pedido que não existe.", mailer.sent());

        section("Moderno: o plano de mudanças");
        Database db2 = Sample.database();
        Mailer mailer2 = new Mailer();
        TxResult ok = Checkout.close(db2, mailer2, C, P, Sample.LINES);
        say("%s", headline(ok));
        if (ok instanceof TxResult.Committed(var applied)) {
            applied.forEach(c -> say("  %s", Checkout.describe(c)));
        }
        say("e-mails depois do COMMIT: %s", mailer2.sent());

        section("Moderno com a falha nos pontos");
        Database db3 = Sample.database();
        db3.failOn("loyalty");
        Mailer mailer3 = new Mailer();
        say("%s", headline(Checkout.close(db3, mailer3, C, P, Sample.LINES)));
        say("estado: %s", Sample.state(db3));
        say("e-mails: %d. O afterCommit só roda se o COMMIT aconteceu.", mailer3.sent().size());

        section("Moderno: a regra recusa antes do BEGIN");
        Database db4 = Sample.database();
        List<Line> six = List.of(new Line("SKU-1", "teclado", 1, 24_990), new Line("SKU-3", "monitor", 6, 129_900));
        say("%s", headline(Checkout.close(db4, new Mailer(), C, "P-2002", six)));
        say("%d escritas e nenhum BEGIN: a regra roda inteira antes de o banco ser tocado.", db4.writes());
    }

    private static String headline(TxResult r) {
        return switch (r) {
            case TxResult.Committed(var applied) -> "Committed: " + applied.size() + " mudanças aplicadas";
            case TxResult.RolledBack(var reason, var discarded, var reached) ->
                    "RolledBack(" + reason + "): " + discarded.size() + " mudanças descartadas"
                            + (reached ? ", depois do BEGIN" : ", sem abrir transação");
        };
    }

    /** O log sem os SELECTs, que só atrapalham a leitura das escritas. */
    private static void printWrites(Database db) {
        long selects = db.log().stream().filter(l -> l.startsWith("SELECT")).count();
        db.log().stream().filter(l -> !l.startsWith("SELECT")).forEach(l -> say("  %s", l));
        say("  (+ %d SELECTs)", selects);
    }
}
