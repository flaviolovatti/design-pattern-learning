package designpatterns.creational.singleton;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.creational.singleton.after.Singletons;
import designpatterns.creational.singleton.before.AppConfig;
import designpatterns.creational.singleton.before.IdGenerator;
import designpatterns.creational.singleton.modern.App;
import designpatterns.creational.singleton.modern.Lazy;

import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Demo do Singleton em 4 cenários.
 * Acompanhe a saída junto com docs/creational/10-singleton.html.
 */
public class SingletonDemo {

    static final int THREADS = 16;

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_race();
        scenario2_correctForms();
        scenario3_globalState();
        scenario4_modern();
    }

    static void scenario1_race() throws Exception {
        title("Cenário 1 — Antes: o singleton ingênuo sob concorrência");
        for (int run = 1; run <= 3; run++) {
            AppConfig.resetForDemo();
            int distinct = race(AppConfig::getInstance);
            say("rodada %d: %d threads chamaram getInstance() juntas → construtor rodou %d vez(es), %d instância(s) distintas",
                    run, THREADS, AppConfig.constructed.get(), distinct);
        }
        say("O 'if (instance == null)' não é atômico: todas passaram pelo if antes de alguma atribuir.");
    }

    static void scenario2_correctForms() throws Exception {
        title("Cenário 2 — Depois: quatro formas corretas");
        int eg = race(Singletons.Eager::get);
        say("%-18s construtor rodou %d vez, instâncias distintas: %d", "Eager", Singletons.Eager.constructed.get(), eg);
        int h = race(Singletons.Holder::get);
        say("%-18s construtor rodou %d vez, instâncias distintas: %d", "Holder idiom", Singletons.Holder.constructed.get(), h);
        int d = race(Singletons.DoubleChecked::get);
        say("%-18s construtor rodou %d vez, instâncias distintas: %d", "Double-checked", Singletons.DoubleChecked.constructed.get(), d);
        int e = race(() -> Singletons.EnumSingleton.INSTANCE);
        say("%-18s instâncias distintas: %d", "Enum", e);

        section("Reflexão: o singleton de classe tem uma porta dos fundos");
        Constructor<Singletons.Holder> c = Singletons.Holder.class.getDeclaredConstructor();
        c.setAccessible(true);
        Singletons.Holder second = c.newInstance();
        say("Holder via setAccessible + newInstance: segunda instância criada? %s (construtor rodou %d vezes)",
                second != Singletons.Holder.get(), Singletons.Holder.constructed.get());
        try {
            Constructor<?> ec = Singletons.EnumSingleton.class.getDeclaredConstructors()[0];
            ec.setAccessible(true);
            ec.newInstance("OUTRO", 1);
        } catch (IllegalArgumentException ex) {
            say("Enum via reflexão: recusado pela JVM (%s)", ex.getMessage());
        }
    }

    static void scenario3_globalState() {
        title("Cenário 3 — O problema que não é de threads: estado global escondido");
        IdGenerator.OrderService orders = new IdGenerator.OrderService();
        say("\"teste A\": cria um pedido e espera PED-1 → %s", orders.create());
        say("\"teste B\": cria um pedido e espera PED-1 → %s  💥 depende de quem rodou antes", orders.create());
        say("OrderService não declara que usa um gerador de ids. A dependência só aparece lendo o corpo do método.");
    }

    static void scenario4_modern() throws Exception {
        title("Cenário 4 — Moderno: uma instância por decisão da composition root");
        App.Wiring prod = App.Wiring.production();
        say("produção: %s, %s, %s  (o mesmo gerador nos dois serviços)", prod.orders().create(), prod.returns().create(), prod.orders().create());
        App.OrderService testA = new App.OrderService(new App.IdGenerator(1));
        App.OrderService testB = new App.OrderService(new App.IdGenerator(1));
        say("teste A: %s   teste B: %s   (cada teste tem o seu; ordem não importa)", testA.create(), testB.create());

        section("Lazy<T>: \"uma vez, na primeira vez\" sem método estático");
        AtomicInteger builds = new AtomicInteger();
        Lazy<String> pool = Lazy.of(() -> {
            builds.incrementAndGet();
            sleep20();
            return "pool de 10 conexões";
        });
        int distinct = race(pool);
        say("%d threads em pool.get(): fábrica rodou %d vez, instâncias distintas: %d", THREADS, builds.get(), distinct);
        say("Singleton de verdade raramente precisa ser da classe. Quase sempre basta ser do contêiner.");
    }

    /** Dispara THREADS chamadas ao mesmo tempo e devolve quantas instâncias distintas voltaram. */
    static int race(Supplier<?> getter) throws Exception {
        Set<Object> seen = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    start.await();
                    seen.add(getter.get());
                    return null;
                });
            }
            start.countDown();
        }
        return seen.size();
    }

    private static void sleep20() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
