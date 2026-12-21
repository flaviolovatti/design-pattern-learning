package designpatterns.concurrency.immutability;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.concurrency.immutability.Interleaving.SimLock;
import designpatterns.concurrency.immutability.after.AtomicStock;
import designpatterns.concurrency.immutability.after.LockedPriceTable;
import designpatterns.concurrency.immutability.after.LockedStock;
import designpatterns.concurrency.immutability.after.LockedWarehouses;
import designpatterns.concurrency.immutability.before.MutablePriceTable;
import designpatterns.concurrency.immutability.before.UnsafeStock;
import designpatterns.concurrency.immutability.before.UnsafeWarehouses;
import designpatterns.concurrency.immutability.modern.Confined;
import designpatterns.concurrency.immutability.modern.Prices.PriceBoard;
import designpatterns.concurrency.immutability.modern.Prices.PriceTable;
import designpatterns.concurrency.immutability.modern.Stocks.Depots;
import designpatterns.concurrency.immutability.modern.Stocks.Purchase;
import designpatterns.concurrency.immutability.modern.Stocks.Sold;
import designpatterns.concurrency.immutability.modern.Stocks.SoldOut;
import designpatterns.concurrency.immutability.modern.Stocks.Stock;
import designpatterns.concurrency.immutability.modern.Stocks.StockCell;
import designpatterns.concurrency.immutability.modern.Stocks.Warehouses;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * Demo de imutabilidade, confinamento e locks com o estoque da Black Friday, a tabela de preços
 * e os depósitos, em 4 cenários. As corridas são reproduzidas por um escalonador simulado
 * (sempre a mesma intercalação); os testes com threads de verdade usam só código correto,
 * cujo resultado não depende da sorte. Acompanhe com docs/concurrency/46-immutability.html.
 */
public class ImmutabilityDemo {

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_stock();
        scenario2_prices();
        scenario3_locks();
        scenario4_immutable();
    }

    static void scenario1_stock() {
        title("Cenário 1 — Antes: o estoque como um int compartilhado");
        section("estoque-- com duas compras ao mesmo tempo (estoque 10)");
        UnsafeStock s = new UnsafeStock(10);
        int[] a = new int[1];
        int[] b = new int[1];
        print(new Interleaving()
                .worker("A", () -> "lê estoque = " + (a[0] = s.read()), () -> { s.write(a[0] - 1); return "grava " + (a[0] - 1); })
                .worker("B", () -> "lê estoque = " + (b[0] = s.read()), () -> { s.write(b[0] - 1); return "grava " + (b[0] - 1); })
                .run("A", "B", "A", "B"));
        say("💥 2 vendas registradas e o estoque em %d (deveria ser 8): uma baixa se perdeu.", s.read());

        section("if (estoque > 0) estoque-- com volatile (última unidade)");
        UnsafeStock last = new UnsafeStock(1);
        print(new Interleaving()
                .worker("A", () -> "checa " + last.read() + " > 0 ✓", () -> { last.decrement(); return "estoque-- → " + last.read(); })
                .worker("B", () -> "checa " + last.read() + " > 0 ✓", () -> { last.decrement(); return "estoque-- → " + last.read(); })
                .run("A", "B", "A", "B"));
        say("💥 2 consoles vendidos para 1 em estoque (estoque %d). O volatile faz B ver o valor certo", last.read());
        say("   na hora em que olha; o problema é o intervalo entre checar e agir.");

        section("Transferência entre depósitos: A leva 5 de SP para RJ, B traz 3 de RJ para SP");
        UnsafeWarehouses w = new UnsafeWarehouses(Sample.SP_UNITS, Sample.RJ_UNITS);
        int[] ra = new int[2];
        int[] rb = new int[2];
        print(new Interleaving()
                .worker("A",
                        () -> "lê SP = " + (ra[0] = w.read("SP")),
                        () -> { w.write("SP", ra[0] - 5); return "grava SP = " + (ra[0] - 5); },
                        () -> "lê RJ = " + (ra[1] = w.read("RJ")),
                        () -> { w.write("RJ", ra[1] + 5); return "grava RJ = " + (ra[1] + 5); })
                .worker("B",
                        () -> "lê RJ = " + (rb[0] = w.read("RJ")),
                        () -> { w.write("RJ", rb[0] - 3); return "grava RJ = " + (rb[0] - 3); },
                        () -> "lê SP = " + (rb[1] = w.read("SP")),
                        () -> { w.write("SP", rb[1] + 3); return "grava SP = " + (rb[1] + 3); })
                .run("A", "B", "B", "B", "A", "B", "A", "A"));
        say("💥 SP %d + RJ %d = %d unidades: 5 consoles que não existem passaram a constar no estoque.",
                w.read("SP"), w.read("RJ"), w.total());
        say("A intercalação é escolhida pelo escalonador; esta é uma das possíveis. Em produção ela aparece");
        say("de vez em quando, num pico de acesso, sem nenhum erro no log.");
    }

    static void scenario2_prices() {
        title("Cenário 2 — Antes: a tabela de preços reajustada no lugar");
        MutablePriceTable t = new MutablePriceTable();
        long before = t.kitTotal();
        long[] seen = new long[2];
        section("O comercial aplica +10% enquanto um carrinho soma o kit teclado + mouse");
        print(new Interleaving()
                .worker("comercial",
                        () -> { t.set(Sample.KEYBOARD, Sample.plusTenPercent(Sample.KEYBOARD_CENTS)); return "teclado → " + brl(t.price(Sample.KEYBOARD)); },
                        () -> { t.set(Sample.MOUSE, Sample.plusTenPercent(Sample.MOUSE_CENTS)); return "mouse → " + brl(t.price(Sample.MOUSE)); })
                .worker("carrinho",
                        () -> "lê teclado = " + brl(seen[0] = t.price(Sample.KEYBOARD)),
                        () -> "lê mouse = " + brl(seen[1] = t.price(Sample.MOUSE)))
                .run("comercial", "carrinho", "carrinho", "comercial"));
        say("kit antes do reajuste: %s · depois: %s", brl(before), brl(t.kitTotal()));
        say("💥 o carrinho cobrou %s: teclado novo com mouse velho, um preço que a tabela nunca teve.", brl(seen[0] + seen[1]));

        section("O formatador compartilhado");
        say("SharedFormats.DELIVERY é um SimpleDateFormat estático: ele guarda um Calendar interno que muda");
        say("a cada format(). Duas threads formatando ao mesmo tempo trocam as datas de entrega entre si,");
        say("ou o parse lança NumberFormatException. Não reproduzimos aqui: depende de qual thread chega primeiro.");
    }

    static void scenario3_locks() throws Exception {
        title("Cenário 3 — Depois: locks e atômicos");
        section("A última unidade com a checagem e a baixa sob o mesmo lock");
        SimLock lock = new SimLock("do estoque");
        int[] units = {1};
        int[] sold = {0};
        print(new Interleaving()
                .worker("A", buyerSteps("A", lock, units, sold))
                .worker("B", buyerSteps("B", lock, units, sold))
                .run("A", "A", "B", "A", "A", "B", "B", "B"));
        say("1 venda, estoque %d: é o que LockedStock.tryBuy() faz com synchronized.", units[0]);

        section("O reajuste sob a trava de escrita (ReadWriteLock)");
        SimLock rw = new SimLock("da tabela");
        long[] table = {Sample.KEYBOARD_CENTS, Sample.MOUSE_CENTS};
        long[] got = new long[2];
        print(new Interleaving()
                .worker("comercial",
                        () -> { rw.lock("comercial"); return "pega a trava de escrita"; },
                        () -> { table[0] = Sample.plusTenPercent(table[0]); return "teclado → " + brl(table[0]); },
                        () -> { table[1] = Sample.plusTenPercent(table[1]); return "mouse → " + brl(table[1]); },
                        () -> { rw.unlock(); return "solta a trava"; })
                .worker("carrinho",
                        () -> { rw.lock("carrinho"); return "pega a trava de leitura"; },
                        () -> "lê teclado = " + brl(got[0] = table[0]),
                        () -> "lê mouse = " + brl(got[1] = table[1]),
                        () -> { rw.unlock(); return "solta a trava"; })
                .run("comercial", "comercial", "carrinho", "comercial", "comercial", "carrinho", "carrinho", "carrinho"));
        say("o carrinho esperou o reajuste terminar e cobrou %s (a tabela inteira nova).", brl(got[0] + got[1]));

        section("O custo: dois locks travados na ordem de chegada");
        Interleaving dead = transfers("SP", "RJ", "RJ", "SP");
        print(dead.run("A", "B", "A", "B"));
        say("A trava SP e quer RJ; B trava RJ e quer SP. Na demo é simulado; num servidor, as duas threads");
        say("ficam paradas e o pool vai sendo consumido até o checkout parar de responder.");

        section("A regra: travar sempre na mesma ordem (alfabética: RJ, depois SP)");
        int[] depots = {Sample.SP_UNITS, Sample.RJ_UNITS};
        Interleaving ordered = transfers(depots, LockedWarehouses.lockOrder("SP", "RJ"), LockedWarehouses.lockOrder("RJ", "SP"));
        print(ordered.run("A", "B", "A", "B"));
        say("SP %d + RJ %d = %d: as duas transferências passaram, uma depois da outra.", depots[0], depots[1], depots[0] + depots[1]);

        section("Com threads de verdade: 1.000 compradores em 8 threads, 500 consoles");
        LockedStock locked = new LockedStock(500);
        AtomicStock atomic = new AtomicStock(500);
        int lockedSold = countTrue(1_000, locked::tryBuy);
        int atomicSold = countTrue(1_000, atomic::tryBuy);
        say("%-28s %d vendidos, %d recusados, estoque %d", "LockedStock (synchronized)", lockedSold, 1_000 - lockedSold, locked.units());
        say("%-28s %d vendidos, %d recusados, estoque %d", "AtomicStock (compareAndSet)", atomicSold, 1_000 - atomicSold, atomic.units());

        LockedPriceTable prices = new LockedPriceTable();
        int mixed = readWhileRepricing(prices::reprice, () -> {
            long[] p = prices.kitPrices();
            return p[0] - p[1];
        });
        say("LockedPriceTable: 4 leitores × 20.000 kits durante 100 reajustes de +R$ 1,00 → %d kits misturados", mixed);

        LockedWarehouses lw = new LockedWarehouses(Sample.SP_UNITS, Sample.RJ_UNITS);
        runAll(1_000, i -> () -> {
            if (i % 2 == 0) {
                lw.transfer("SP", "RJ", 1);
            } else {
                lw.transfer("RJ", "SP", 1);
            }
            return null;
        });
        say("LockedWarehouses: 1.000 transferências em sentidos opostos → SP %d, RJ %d, total %d, sem deadlock",
                lw.units("SP"), lw.units("RJ"), lw.units("SP") + lw.units("RJ"));
        say("Esses números saem iguais em toda execução: com o código certo, o resultado não depende da sorte.");
    }

    static void scenario4_immutable() throws Exception {
        title("Cenário 4 — Moderno: valores imutáveis publicados de uma vez");
        section("O carrinho lê de uma versão; o reajuste publica outra");
        PriceBoard board = new PriceBoard();
        PriceTable[] snap = new PriceTable[1];
        PriceTable[] draft = new PriceTable[1];
        long[] got = new long[2];
        print(new Interleaving()
                .worker("carrinho",
                        () -> "pega a versão vigente: v" + (snap[0] = board.current()).version(),
                        () -> "lê teclado = " + brl(got[0] = snap[0].price(Sample.KEYBOARD)) + " (v" + snap[0].version() + ")",
                        () -> "lê mouse = " + brl(got[1] = snap[0].price(Sample.MOUSE)) + " (v" + snap[0].version() + ")")
                .worker("comercial",
                        () -> "monta a v2 numa cópia: kit " + brl((draft[0] = board.current().repriced(Sample::plusTenPercent)).kitTotal()),
                        () -> { board.publish(draft[0]); return "publica a v2 (AtomicReference.set)"; })
                .run("carrinho", "comercial", "comercial", "carrinho", "carrinho"));
        say("o carrinho cobrou %s, inteiro da v1; o próximo carrinho pega a v%d e cobra %s.",
                brl(got[0] + got[1]), board.current().version(), brl(board.current().kitTotal()));
        try {
            board.current().prices().put(Sample.KEYBOARD, 1L);
        } catch (UnsupportedOperationException e) {
            say("prices().put(...) numa versão publicada → UnsupportedOperationException: ninguém altera depois.");
        }

        section("Com threads de verdade, sem nenhum lock");
        PriceBoard stress = new PriceBoard();
        int mixed = readWhileRepricing(c -> stress.reprice(c), () -> {
            PriceTable v = stress.current();
            return v.price(Sample.KEYBOARD) - v.price(Sample.MOUSE);
        });
        say("PriceBoard: 4 leitores × 20.000 kits durante 100 reajustes → %d kits misturados, versão final v%d",
                mixed, stress.current().version());

        section("O estoque continua precisando de uma operação atômica");
        StockCell cell = new StockCell(1);
        Stock[] sa = new Stock[1];
        Stock[] sb = new Stock[1];
        print(new Interleaving()
                .worker("A",
                        () -> "lê " + (sa[0] = cell.current()),
                        () -> "compareAndSet(" + sa[0] + " → Stock[units=0]) " + (cell.compareAndSet(sa[0], new Stock(0)) ? "✓" : "✗"))
                .worker("B",
                        () -> "lê " + (sb[0] = cell.current()),
                        () -> "compareAndSet(" + sb[0] + " → Stock[units=0]) " + (cell.compareAndSet(sb[0], new Stock(0)) ? "✓" : "✗ outra thread trocou a versão"),
                        () -> "relê " + cell.current() + " → " + describe(cell.tryBuy()))
                .run("A", "B", "A", "B", "B"));
        say("Um record imutável não impede duas vendas da mesma unidade; quem impede é o compareAndSet.");
        StockCell many = new StockCell(500);
        int sold = countTrue(1_000, () -> many.tryBuy() instanceof Sold);
        say("StockCell: 1.000 compradores em 8 threads → %d Sold, %d SoldOut, estoque %d", sold, 1_000 - sold, many.current().units());

        section("Os dois depósitos num valor só");
        Depots depots = new Depots(Sample.SP_UNITS, Sample.RJ_UNITS);
        Warehouses[] wa = new Warehouses[1];
        Warehouses[] wb = new Warehouses[1];
        print(new Interleaving()
                .worker("A",
                        () -> "lê " + (wa[0] = depots.current()),
                        () -> "troca por " + wa[0].move("SP", 5) + " " + (depots.compareAndSet(wa[0], wa[0].move("SP", 5)) ? "✓" : "✗"))
                .worker("B",
                        () -> "lê " + (wb[0] = depots.current()),
                        () -> "troca por " + wb[0].move("RJ", 3) + " " + (depots.compareAndSet(wb[0], wb[0].move("RJ", 3)) ? "✓" : "✗ versão mudou"),
                        () -> { Warehouses fresh = depots.current(); return "relê " + fresh + ", troca por " + fresh.move("RJ", 3) + " " + (depots.compareAndSet(fresh, fresh.move("RJ", 3)) ? "✓" : "✗"); })
                .run("A", "B", "A", "B", "B"));
        say("total %d: sem lock não há ordem de lock para errar, e nenhuma unidade nasce do nada.", depots.current().total());
        Depots stressDepots = new Depots(Sample.SP_UNITS, Sample.RJ_UNITS);
        runAll(1_000, i -> () -> stressDepots.transfer(i % 2 == 0 ? "SP" : "RJ", 1));
        say("Depots: 1.000 transferências em sentidos opostos → %s, total %d",
                stressDepots.current(), stressDepots.current().total());

        section("Confinamento: o que não é compartilhado não precisa de trava");
        long total = Confined.checkoutAll(1_000, 4_990);
        say("1.000 carrinhos, um por virtual thread, cada um com a própria lista: total %s", brl(total));
        say("DateTimeFormatter compartilhado e imutável: entrega em %s", Confined.deliveryDate(LocalDate.of(2026, 11, 27)));
        say("Resumo: imutável para o que é lido muito e muda de vez em quando; atômico para contadores;");
        say("lock quando várias variáveis precisam mudar juntas e não cabem num valor só.");
    }

    // ---------- apoio ----------

    private static Interleaving.Step[] buyerSteps(String who, SimLock lock, int[] units, int[] sold) {
        boolean[] ok = new boolean[1];
        return new Interleaving.Step[] {
            () -> { lock.lock(who); return "pega o lock"; },
            () -> { ok[0] = units[0] > 0; return "checa " + units[0] + " > 0 " + (ok[0] ? "✓" : "✗"); },
            () -> {
                if (ok[0]) {
                    units[0]--;
                    sold[0]++;
                    return "estoque-- → " + units[0];
                }
                return "recusa: esgotado";
            },
            () -> { lock.unlock(); return "solta o lock"; }
        };
    }

    /** Duas transferências que travam na ordem dada; só para mostrar o deadlock (sem mexer em estoque). */
    private static Interleaving transfers(String a1, String a2, String b1, String b2) {
        return transfers(new int[] {Sample.SP_UNITS, Sample.RJ_UNITS}, List.of(a1, a2), List.of(b1, b2));
    }

    private static Interleaving transfers(int[] depots, List<String> orderA, List<String> orderB) {
        java.util.Map<String, SimLock> locks = java.util.Map.of("SP", new SimLock("SP"), "RJ", new SimLock("RJ"));
        return new Interleaving()
                .worker("A", transferSteps("A", locks, orderA, depots, "SP", 5))
                .worker("B", transferSteps("B", locks, orderB, depots, "RJ", 3));
    }

    private static Interleaving.Step[] transferSteps(String who, java.util.Map<String, SimLock> locks, List<String> order,
                                                     int[] depots, String from, int qty) {
        return new Interleaving.Step[] {
            () -> { locks.get(order.get(0)).lock(who); return "trava " + order.get(0); },
            () -> { locks.get(order.get(1)).lock(who); return "trava " + order.get(1); },
            () -> {
                int sign = "SP".equals(from) ? 1 : -1;
                depots[0] -= sign * qty;
                depots[1] += sign * qty;
                return "move " + qty + " de " + from + " · SP " + depots[0] + ", RJ " + depots[1];
            },
            () -> { locks.get(order.get(1)).unlock(); locks.get(order.get(0)).unlock(); return "solta os dois"; }
        };
    }

    private static int countTrue(int tasks, BooleanSupplier op) throws Exception {
        List<Boolean> results = runAll(tasks, i -> op::getAsBoolean);
        return (int) results.stream().filter(b -> b).count();
    }

    private static <T> List<T> runAll(int tasks, java.util.function.IntFunction<Callable<T>> task) throws Exception {
        List<Future<T>> fs = new ArrayList<>();
        try (ExecutorService exec = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < tasks; i++) {
                fs.add(exec.submit(task.apply(i)));
            }
        }
        List<T> out = new ArrayList<>();
        for (Future<T> f : fs) {
            out.add(f.get());
        }
        return out;
    }

    /**
     * 4 leitores leem o kit 20.000 vezes cada enquanto 100 reajustes de +R$ 1,00 sobem os dois preços juntos.
     * Num kit consistente, teclado − mouse é sempre R$ 100,00; qualquer outro valor é um kit misturado.
     */
    private static int readWhileRepricing(java.util.function.Consumer<java.util.function.LongUnaryOperator> reprice,
                                          LongSupplier gap) throws Exception {
        long expected = Sample.KEYBOARD_CENTS - Sample.MOUSE_CENTS;
        List<Callable<Integer>> work = new ArrayList<>();
        work.add(() -> {
            for (int i = 0; i < 100; i++) {
                reprice.accept(c -> c + 100);
            }
            return 0;
        });
        for (int r = 0; r < 4; r++) {
            work.add(() -> {
                int bad = 0;
                for (int i = 0; i < 20_000; i++) {
                    if (gap.getAsLong() != expected) {
                        bad++;
                    }
                }
                return bad;
            });
        }
        int mixed = 0;
        try (ExecutorService exec = Executors.newFixedThreadPool(5)) {
            for (Future<Integer> f : exec.invokeAll(work)) {
                mixed += f.get();
            }
        }
        return mixed;
    }

    private static String describe(Purchase p) {
        return switch (p) {
            case Sold(var left) -> "Sold, restam " + left;
            case SoldOut() -> "SoldOut";
        };
    }

    private static void print(List<String> log) {
        log.forEach(l -> say("  %s", l));
    }
}
