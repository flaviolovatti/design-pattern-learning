package designpatterns.idioms.executearound;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.idioms.executearound.Sample.Order;
import designpatterns.idioms.executearound.Sample.Status;
import designpatterns.idioms.executearound.after.Exports;
import designpatterns.idioms.executearound.after.Report;
import designpatterns.idioms.executearound.after.Timing;
import designpatterns.idioms.executearound.after.Transactions;
import designpatterns.idioms.executearound.before.CancelService;
import designpatterns.idioms.executearound.before.CheckoutService;
import designpatterns.idioms.executearound.before.ExportJob;
import designpatterns.idioms.executearound.before.ReportQuery;
import designpatterns.idioms.executearound.before.TransferService;
import designpatterns.idioms.executearound.modern.Db;
import designpatterns.idioms.executearound.modern.Reports;
import designpatterns.idioms.executearound.modern.Stock;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Demo do Execute Around e da Fluent Interface com recursos da loja em 4 cenários.
 * Acompanhe a saída junto com docs/idioms/47-execute-around.html.
 */
public class ExecuteAroundDemo {

    static final int CANCELS = 33;
    static final String FILE = "pedidos-2026-12.csv";

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_leaks();
        scenario2_maskingAndSetters();
        scenario3_after();
        scenario4_modern();
    }

    static void scenario1_leaks() {
        title("Cenário 1 — Antes: o try/finally copiado em quatro classes, e duas cópias erradas");
        Pool pool = new Pool(Sample.store(), 10);
        CancelService cancel = new CancelService(pool);
        CheckoutService checkout = new CheckoutService(pool);

        section("O app cancela P-7001 a P-7033 (pool de 10 conexões)");
        int refused = 0;
        for (int i = 1; i <= CANCELS; i++) {
            String r = cancel.cancel("P-" + (7000 + i));
            if (r.startsWith("recusado")) {
                refused++;
                if (refused <= 2 || refused == 10) {
                    say("P-%d → %s   (conexões em uso: %d)", 7000 + i, r, pool.open());
                }
            }
        }
        say("%d recusas; conexões em uso depois do lote: %d de %d", refused, pool.open(), pool.max());
        say("💥 Cada recusa saiu pelo catch, sem rollback e sem close: %d conexões que nunca voltaram.", pool.open());

        section("Em seguida, 5 clientes tentam fechar a compra");
        for (int i = 1; i <= 5; i++) {
            say("checkout P-80%02d → %s", i, checkout.place("P-80" + String.format("%02d", i)));
        }
        say("💥 O checkout está certo, mas não tem conexão: o vazamento de outra classe parou a loja.");

        section("Transferências de 5 unidades a partir do CD-SP");
        Pool p2 = new Pool(Sample.store(), 10);
        TransferService transfer = new TransferService(p2);
        int total0 = p2.store().totalStock();
        for (String to : List.of("CD-RJ", "CD-PE", "CD-MG", "CD-PE")) {
            say("CD-SP → %s: %s", to, transfer.transfer("CD-SP", to, 5));
        }
        say("estoque: CD-SP %d · total %d → %d", p2.store().stock("CD-SP"), total0, p2.store().totalStock());
        say("💥 %d unidades sumiram: o return do meio saiu sem rollback, e o driver fez COMMIT do débito ao fechar (%d COMMITs implícitos).",
                total0 - p2.store().totalStock(), p2.implicitCommits());
    }

    static void scenario2_maskingAndSetters() {
        title("Cenário 2 — Antes: a exceção do close() esconde a causa, e a consulta com setters");
        List<Order> orders = Sample.orders();

        section("Exportação noturna com disco livre");
        exportBefore(Disk.withSpace(), orders);
        section("A mesma exportação com o disco cheio");
        exportBefore(Disk.full(), orders);
        say("💥 O log mostra o disco, e a causa real (o P-7013 sem cliente) sumiu: o finally lançou por cima.");

        section("Relatório \"receita paga por região em dezembro, top 3\"");
        ReportQuery q = new ReportQuery();
        q.setStatus(Status.PAGO);
        q.setLimit(3);
        print(q.run(orders));                       // esqueceram o setMonth
        say("certo (só dezembro):");
        print(Report.of(orders).where(Status.PAGO).in(Month.DECEMBER).top(3));
        say("💥 Sem setMonth, a consulta roda sobre novembro e dezembro: nada obriga a informar o período.");

        section("A mesma instância reaproveitada para \"todos os pedidos de dezembro\"");
        q.setMonth(Month.DECEMBER);
        q.setLimit(0);
        long reused = q.run(orders).values().stream().mapToLong(Long::longValue).sum();
        long all = orders.stream().filter(o -> o.month() == Month.DECEMBER).mapToLong(Order::amountCents).sum();
        say("total do relatório: %s · total real de dezembro: %s", brl(reused), brl(all));
        say("💥 O setStatus(PAGO) da consulta anterior continuou lá: enviados e cancelados ficaram de fora.");
    }

    static void exportBefore(Disk disk, List<Order> orders) {
        try {
            new ExportJob(disk).export(FILE, orders);
            say("exportados: %d", disk.linesWritten());
        } catch (Exception e) {
            say("log: falha na exportação: %s", e.getMessage());
            say("     suprimidas: %d · arquivos abertos: %d", e.getSuppressed().length, disk.openFiles());
        }
    }

    static void scenario3_after() throws Exception {
        title("Cenário 3 — Depois: Execute Around para conexão, arquivo e medição, e a interface fluente");
        Pool pool = new Pool(Sample.store(), 10);
        designpatterns.idioms.executearound.after.CancelService cancel = new designpatterns.idioms.executearound.after.CancelService(pool);

        section("Os mesmos 33 cancelamentos, com inTransaction(pool, c -> ...)");
        int refused = 0;
        for (int i = 1; i <= CANCELS; i++) {
            if (cancel.cancel("P-" + (7000 + i)).startsWith("recusado")) {
                refused++;
            }
        }
        say("%d recusas · %d ROLLBACKs · conexões em uso: %d de %d", refused, pool.rollbacks(), pool.open(), pool.max());
        int placed = 0;
        for (int i = 1; i <= 5; i++) {
            String id = "P-80" + String.format("%02d", i);
            placed += Transactions.inTransaction(pool, c -> {
                c.insertOrder(id);
                return 1;
            });
        }
        say("os 5 checkouts seguintes: %d gravados", placed);

        section("timed(...) em volta de dois cancelamentos (relógio simulado: 15 ms por comando)");
        List<String> log = new ArrayList<>();
        for (String id : List.of("P-7034", "P-7036")) {
            try {
                Timing.timed(pool.store(), log, "cancelar " + id, () -> Transactions.inTransaction(pool, c -> {
                    c.cancel(id);
                    return null;
                }));
            } catch (SQLException e) {
                // a medição já foi registrada
            }
        }
        log.forEach(l -> say("métrica: %s", l));
        say("A falha também tem duração: o finally do timed registra os dois caminhos.");

        section("As mesmas transferências; o destino inativo agora é exceção");
        Pool p2 = new Pool(Sample.store(), 10);
        designpatterns.idioms.executearound.after.TransferService transfer = new designpatterns.idioms.executearound.after.TransferService(p2);
        int total0 = p2.store().totalStock();
        for (String to : List.of("CD-RJ", "CD-PE", "CD-MG", "CD-PE")) {
            say("CD-SP → %s: %s", to, transfer.transfer("CD-SP", to, 5));
        }
        say("estoque: CD-SP %d · total %d → %d · COMMITs implícitos: %d", p2.store().stock("CD-SP"), total0, p2.store().totalStock(), p2.implicitCommits());

        section("Exportação com o disco cheio, via withExportFile");
        Disk disk = Disk.full();
        try {
            Exports.withExportFile(disk, FILE, f -> {
                for (Order o : Sample.orders()) {
                    f.write(ExportFile.line(o));
                }
            });
        } catch (Exception e) {
            say("log: falha na exportação: %s", e.getMessage());
            for (Throwable s : e.getSuppressed()) {
                say("     suprimida: %s", s.getMessage());
            }
            say("     arquivos abertos: %d", disk.openFiles());
        }

        section("O relatório como frase: Report.of(orders).where(PAGO).in(DECEMBER).top(3)");
        List<Order> orders = Sample.orders();
        Report base = Report.of(orders);
        print(base.where(Status.PAGO).in(Month.DECEMBER).top(3));
        long all = base.in(Month.DECEMBER).top(6).values().stream().mapToLong(Long::longValue).sum();
        say("base.in(DECEMBER).top(6) soma %s: o where(PAGO) de antes não vazou para cá", brl(all));
        try {
            base.in(Month.DECEMBER).top(0);
        } catch (IllegalArgumentException e) {
            say("top(0) → %s", e.getMessage());
        }
        say("E sem in(...) não existe top(...): o período deixou de ser esquecível, porque o compilador não oferece o método.");
    }

    static void scenario4_modern() throws Exception {
        title("Cenário 4 — Moderno: try-with-resources, o rollback como padrão e records com withers");
        Pool pool = new Pool(Sample.store(), 10);
        Db db = new Db(pool);

        section("Db.inTransaction(c -> ...) com try-with-resources por dentro");
        int refused = 0;
        for (int i = 1; i <= CANCELS; i++) {
            String id = "P-" + (7000 + i);
            try {
                db.inTransaction(c -> {
                    c.cancel(id);
                    return null;
                });
            } catch (SQLException e) {
                refused++;
            }
        }
        say("%d recusas · %d ROLLBACKs · conexões em uso: %d de %d", refused, pool.rollbacks(), pool.open(), pool.max());

        section("A transferência com o return no meio, como no antes");
        Pool p2 = new Pool(Sample.store(), 10);
        Stock stock = new Stock(new Db(p2));
        int total0 = p2.store().totalStock();
        for (String to : List.of("CD-RJ", "CD-PE", "CD-MG", "CD-PE")) {
            say("CD-SP → %s: %s", to, stock.transfer("CD-SP", to, 5));
        }
        say("estoque: CD-SP %d · total %d → %d · COMMITs implícitos: %d", p2.store().stock("CD-SP"), total0, p2.store().totalStock(), p2.implicitCommits());
        say("O return continua lá. O que mudou é o padrão: sem commit(), o close() faz ROLLBACK.");

        section("Exportação com try-with-resources e o disco cheio");
        Disk disk = Disk.full();
        try (ExportFile f = ExportFile.open(disk, FILE)) {
            for (Order o : Sample.orders()) {
                f.write(ExportFile.line(o));
            }
        } catch (IOException | IllegalStateException e) {
            say("log: falha na exportação: %s", e.getMessage());
            for (Throwable s : e.getSuppressed()) {
                say("     suprimida: %s", s.getMessage());
            }
        }
        say("Mesmo resultado do Exports.withExportFile, sem escrever o addSuppressed: o compilador gera.");

        section("Reports.Report como record: of(orders, DECEMBER).where(PAGO)");
        Reports.Report r = Reports.Report.of(Sample.orders(), Month.DECEMBER).where(Status.PAGO);
        say("%s", r);
        print(r.rows());
        say("igual ao clássico: %s", r.rows().equals(Report.of(Sample.orders()).where(Status.PAGO).in(Month.DECEMBER).top(3)));
        try {
            r.top(0);
        } catch (IllegalArgumentException e) {
            say("r.top(0) → %s", e.getMessage());
        }
        say("Builder × Fluent Interface: o builder (08) acumula e termina num build(); aqui cada passo já é um relatório válido.");
    }

    static void print(Map<String, Long> rows) {
        say("%s", rows.entrySet().stream().map(e -> e.getKey() + " " + brl(e.getValue())).collect(Collectors.joining(" · ")));
    }
}
