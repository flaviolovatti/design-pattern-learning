package designpatterns;

import designpatterns.api.retry.RetryDemo;
import designpatterns.api.tolerant.TolerantDemo;
import designpatterns.architecture.acl.AclDemo;
import designpatterns.architecture.aggregate.AggregateDemo;
import designpatterns.architecture.datamapper.DataMapperDemo;
import designpatterns.architecture.domainevents.DomainEventsDemo;
import designpatterns.architecture.dto.DtoDemo;
import designpatterns.architecture.identitymap.IdentityMapDemo;
import designpatterns.architecture.optimisticlock.OptimisticLockDemo;
import designpatterns.architecture.outbox.OutboxDemo;
import designpatterns.architecture.pipes.PipesAndFiltersDemo;
import designpatterns.architecture.ports.PortsAndAdaptersDemo;
import designpatterns.architecture.repository.RepositoryDemo;
import designpatterns.architecture.servicelayer.ServiceLayerDemo;
import designpatterns.architecture.specification.SpecificationDemo;
import designpatterns.architecture.unitofwork.UnitOfWorkDemo;
import designpatterns.behavioral.chainofresponsibility.ChainOfResponsibilityDemo;
import designpatterns.behavioral.interpreter.InterpreterDemo;
import designpatterns.behavioral.command.CommandDemo;
import designpatterns.behavioral.iterator.IteratorDemo;
import designpatterns.behavioral.mediator.MediatorDemo;
import designpatterns.behavioral.memento.MementoDemo;
import designpatterns.behavioral.observer.ObserverDemo;
import designpatterns.behavioral.state.StateDemo;
import designpatterns.behavioral.strategy.StrategyDemo;
import designpatterns.behavioral.templatemethod.TemplateMethodDemo;
import designpatterns.behavioral.visitor.VisitorDemo;
import designpatterns.concurrency.futures.FuturesDemo;
import designpatterns.concurrency.immutability.ImmutabilityDemo;
import designpatterns.concurrency.producerconsumer.ProducerConsumerDemo;
import designpatterns.creational.abstractfactory.AbstractFactoryDemo;
import designpatterns.creational.builder.BuilderDemo;
import designpatterns.creational.factorymethod.FactoryMethodDemo;
import designpatterns.creational.prototype.PrototypeDemo;
import designpatterns.creational.singleton.SingletonDemo;
import designpatterns.dsl.combinators.CombinatorsDemo;
import designpatterns.idioms.adt.AdtDemo;
import designpatterns.idioms.executearound.ExecuteAroundDemo;
import designpatterns.idioms.nullobject.NullObjectDemo;
import designpatterns.idioms.result.ResultDemo;
import designpatterns.idioms.valueobject.ValueObjectDemo;
import designpatterns.integration.router.RouterDemo;
import designpatterns.integration.splitter.SplitterDemo;
import designpatterns.principles.dip.DipDemo;
import designpatterns.principles.isp.IspDemo;
import designpatterns.principles.lsp.LspDemo;
import designpatterns.principles.ocp.OcpDemo;
import designpatterns.principles.srp.SrpDemo;
import designpatterns.structural.adapter.AdapterDemo;
import designpatterns.structural.bridge.BridgeDemo;
import designpatterns.structural.composite.CompositeDemo;
import designpatterns.structural.decorator.DecoratorDemo;
import designpatterns.structural.facade.FacadeDemo;
import designpatterns.structural.flyweight.FlyweightDemo;
import designpatterns.structural.proxy.ProxyDemo;
import designpatterns.ui.mvvm.MvvmDemo;
import designpatterns.ui.store.StoreDemo;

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
            new Example("16", "flyweight", "Flyweight", "structural/16-flyweight.html", FlyweightDemo::main),
            new Example("17", "template-method", "Template Method", "behavioral/17-template-method.html", TemplateMethodDemo::main),
            new Example("18", "chain-of-responsibility", "Chain of Responsibility", "behavioral/18-chain-of-responsibility.html", ChainOfResponsibilityDemo::main),
            new Example("19", "memento", "Memento", "behavioral/19-memento.html", MementoDemo::main),
            new Example("20", "iterator", "Iterator", "behavioral/20-iterator.html", IteratorDemo::main),
            new Example("21", "mediator", "Mediator", "behavioral/21-mediator.html", MediatorDemo::main),
            new Example("22", "visitor", "Visitor", "behavioral/22-visitor.html", VisitorDemo::main),
            new Example("23", "interpreter", "Interpreter", "behavioral/23-interpreter.html", InterpreterDemo::main),
            new Example("24", "repository", "Repository", "architecture/24-repository.html", RepositoryDemo::main),
            new Example("25", "specification", "Specification", "architecture/25-specification.html", SpecificationDemo::main),
            new Example("26", "ports", "Ports & Adapters", "architecture/26-ports-and-adapters.html", PortsAndAdaptersDemo::main),
            new Example("27", "data-mapper", "Data Mapper", "architecture/27-data-mapper.html", DataMapperDemo::main),
            new Example("28", "identity-map", "Identity Map", "architecture/28-identity-map.html", IdentityMapDemo::main),
            new Example("29", "unit-of-work", "Unit of Work", "architecture/29-unit-of-work.html", UnitOfWorkDemo::main),
            new Example("30", "service-layer", "Service Layer", "architecture/30-service-layer.html", ServiceLayerDemo::main),
            new Example("31", "dto", "DTO", "architecture/31-dto.html", DtoDemo::main),
            new Example("32", "pipes-and-filters", "Pipes and Filters", "architecture/32-pipes-and-filters.html", PipesAndFiltersDemo::main),
            new Example("33", "srp", "Single Responsibility (SRP)", "principles/33-srp.html", SrpDemo::main),
            new Example("34", "ocp", "Open/Closed (OCP)", "principles/34-ocp.html", OcpDemo::main),
            new Example("35", "lsp", "Liskov Substitution (LSP)", "principles/35-lsp.html", LspDemo::main),
            new Example("36", "isp", "Interface Segregation (ISP)", "principles/36-isp.html", IspDemo::main),
            new Example("37", "dip", "Dependency Inversion (DIP)", "principles/37-dip.html", DipDemo::main),
            new Example("38", "value-object", "Value Object", "idioms/38-value-object.html", ValueObjectDemo::main),
            new Example("39", "null-object", "Null Object", "idioms/39-null-object.html", NullObjectDemo::main),
            new Example("40", "result", "Result (Either)", "idioms/40-result.html", ResultDemo::main),
            new Example("41", "domain-events", "Domain Events", "architecture/41-domain-events.html", DomainEventsDemo::main),
            new Example("42", "outbox", "Transactional Outbox", "architecture/42-outbox.html", OutboxDemo::main),
            new Example("43", "acl", "Anti-Corruption Layer e Strangler Fig", "architecture/43-anti-corruption-layer.html", AclDemo::main),
            new Example("44", "producer-consumer", "Producer-Consumer", "concurrency/44-producer-consumer.html", ProducerConsumerDemo::main),
            new Example("45", "completable-future", "Future e CompletableFuture", "concurrency/45-completable-future.html", FuturesDemo::main),
            new Example("46", "immutability", "Imutabilidade, confinamento e locks", "concurrency/46-immutability.html", ImmutabilityDemo::main),
            new Example("47", "execute-around", "Execute Around e Fluent Interface", "idioms/47-execute-around.html", ExecuteAroundDemo::main),
            new Example("48", "aggregate", "Aggregate", "architecture/48-aggregate.html", AggregateDemo::main),
            new Example("49", "optimistic-lock", "Optimistic Offline Lock", "architecture/49-optimistic-offline-lock.html", OptimisticLockDemo::main),
            new Example("50", "tolerant-reader", "Tolerant Reader e evolução de API", "api/50-tolerant-reader.html", TolerantDemo::main),
            new Example("51", "retry-backoff", "Retry com backoff, jitter e idempotência", "api/51-retry-backoff.html", RetryDemo::main),
            new Example("52", "parser-combinators", "Parser combinators", "dsl/52-parser-combinators.html", CombinatorsDemo::main),
            new Example("53", "content-based-router", "Content-Based Router", "integration/53-content-based-router.html", RouterDemo::main),
            new Example("54", "splitter-aggregator", "Splitter e Aggregator", "integration/54-splitter-aggregator.html", SplitterDemo::main),
            new Example("55", "algebraic-data-types", "Tipos algébricos (sealed, records e switch)", "idioms/55-algebraic-data-types.html", AdtDemo::main),
            new Example("56", "mvvm", "MVP e MVVM", "ui/56-mvvm.html", MvvmDemo::main),
            new Example("57", "store-reducer", "Store e reducer (Flux e Redux)", "ui/57-store-reducer.html", StoreDemo::main)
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
            System.out.printf("  %s  %-24s %s%n", e.number(), e.id(), e.title());
        }
    }
}
