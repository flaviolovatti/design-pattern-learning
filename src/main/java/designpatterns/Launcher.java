package designpatterns;

import designpatterns.behavioral.command.CommandDemo;
import designpatterns.behavioral.observer.ObserverDemo;
import designpatterns.behavioral.state.StateDemo;
import designpatterns.behavioral.strategy.StrategyDemo;
import designpatterns.creational.abstractfactory.AbstractFactoryDemo;
import designpatterns.creational.builder.BuilderDemo;
import designpatterns.creational.factorymethod.FactoryMethodDemo;
import designpatterns.creational.prototype.PrototypeDemo;
import designpatterns.creational.singleton.SingletonDemo;
import designpatterns.structural.adapter.AdapterDemo;
import designpatterns.structural.bridge.BridgeDemo;
import designpatterns.structural.composite.CompositeDemo;
import designpatterns.structural.decorator.DecoratorDemo;
import designpatterns.structural.facade.FacadeDemo;
import designpatterns.structural.flyweight.FlyweightDemo;
import designpatterns.structural.proxy.ProxyDemo;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Ponto de entrada único para todos os exemplos.
 *
 * <pre>
 *   Launcher            lista os exemplos
 *   Launcher 3          roda o exemplo pelo número
 *   Launcher decorator  roda o exemplo pelo id
 * </pre>
 *
 * Cada exemplo tem três versões em subpacotes: {@code before} (o código sem o pattern),
 * {@code after} (o pattern clássico) e {@code modern} (o mesmo problema com Java atual).
 * Cada demo continua tendo o seu próprio {@code main} e pode ser rodada direto pela IDE.
 * Para adicionar um exemplo novo: crie o pacote com a classe {@code XxxDemo} e registre uma linha em {@link #EXAMPLES}.
 */
public final class Launcher {

    @FunctionalInterface
    interface Demo {
        void run(String[] args) throws Exception;
    }

    record Example(String number, String id, String title, String doc, Demo demo) {
    }

    static final List<Example> EXAMPLES = List.of(
            new Example("01", "strategy", "Strategy", "behavioral/01-strategy.html", StrategyDemo::main),
            new Example("02", "observer", "Observer", "behavioral/02-observer.html", ObserverDemo::main),
            new Example("03", "decorator", "Decorator", "structural/03-decorator.html", DecoratorDemo::main),
            new Example("04", "command", "Command", "behavioral/04-command.html", CommandDemo::main),
            new Example("05", "state", "State", "behavioral/05-state.html", StateDemo::main),
            new Example("06", "factory-method", "Factory Method", "creational/06-factory-method.html", FactoryMethodDemo::main),
            new Example("07", "abstract-factory", "Abstract Factory", "creational/07-abstract-factory.html", AbstractFactoryDemo::main),
            new Example("08", "builder", "Builder", "creational/08-builder.html", BuilderDemo::main),
            new Example("09", "prototype", "Prototype", "creational/09-prototype.html", PrototypeDemo::main),
            new Example("10", "singleton", "Singleton", "creational/10-singleton.html", SingletonDemo::main),
            new Example("11", "adapter", "Adapter", "structural/11-adapter.html", AdapterDemo::main),
            new Example("12", "proxy", "Proxy", "structural/12-proxy.html", ProxyDemo::main),
            new Example("13", "composite", "Composite", "structural/13-composite.html", CompositeDemo::main),
            new Example("14", "facade", "Facade", "structural/14-facade.html", FacadeDemo::main),
            new Example("15", "bridge", "Bridge", "structural/15-bridge.html", BridgeDemo::main),
            new Example("16", "flyweight", "Flyweight", "structural/16-flyweight.html", FlyweightDemo::main)
    );

    private Launcher() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printList();
            return;
        }
        Optional<Example> found = find(args[0]);
        if (found.isEmpty()) {
            System.out.println("Exemplo não encontrado: " + args[0]);
            printList();
            System.exit(1);
        }
        Example e = found.get();
        System.out.printf("▶ %s %s  (página: docs/%s)%n", e.number(), e.title(), e.doc());
        e.demo().run(Arrays.copyOfRange(args, 1, args.length));
    }

    static Optional<Example> find(String key) {
        String k = key.toLowerCase();
        return EXAMPLES.stream()
                .filter(e -> e.number().equals(k) || e.id().equals(k) || String.valueOf(Integer.parseInt(e.number())).equals(k))
                .findFirst();
    }

    private static void printList() {
        System.out.println("Uso: Launcher <número|id>\n");
        for (Example e : EXAMPLES) {
            System.out.printf("  %s  %-17s %s%n", e.number(), e.id(), e.title());
        }
    }
}
