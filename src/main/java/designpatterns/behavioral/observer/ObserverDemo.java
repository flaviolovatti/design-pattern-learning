package designpatterns.behavioral.observer;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.observer.after.EventPublisher;
import designpatterns.behavioral.observer.after.OrderPaid;
import designpatterns.behavioral.observer.after.OrderService;
import designpatterns.behavioral.observer.after.Subscription;
import designpatterns.behavioral.observer.modern.EventBus;
import designpatterns.behavioral.observer.modern.OrderEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Flow;
import java.util.concurrent.SubmissionPublisher;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demo do Observer com o pagamento de um pedido em 5 cenários.
 * Acompanhe a saída junto com docs/behavioral/02-observer.html.
 */
public class ObserverDemo {

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_afterSync();
        scenario3_async();
        scenario4_lapsedListener();
        scenario5_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o OrderService chama todo mundo");
        var service = new designpatterns.behavioral.observer.before.OrderService();
        reset(false);
        long t = System.nanoTime();
        service.pay("P-1001", "ana", 25_900);
        say("Tudo no ar: %d ms para responder ao cliente", ms(t));
        Services.log.forEach(l -> say("  ✓ %s", l));

        section("O analytics cai");
        reset(true);
        try {
            service.pay("P-1002", "bruno", 18_000);
        } catch (IllegalStateException e) {
            say("💥 O cliente vê erro no pagamento: %s", e.getMessage());
        }
        Services.log.forEach(l -> say("  ✓ %s", l));
        say("  ✗ pontos de fidelidade: nunca rodou (vinha depois do analytics)");
        say("Estoque reservado e e-mail de confirmação enviado para um pagamento que o cliente viu falhar.");
        say("Um serviço secundário derrubou o fluxo principal.");
    }

    static void scenario2_afterSync() {
        title("Cenário 2 — Depois: publica o evento, cada observador isolado");
        List<String> errors = new ArrayList<>();
        EventPublisher<OrderPaid> paid = EventPublisher.sync((who, ex) -> errors.add(who + ": " + ex.getMessage()));
        subscribeAll(paid);
        OrderService service = new OrderService(paid);

        reset(true);
        service.pay("P-1002", "bruno", 18_000);
        say("Analytics fora do ar, mas o pagamento seguiu:");
        Services.log.forEach(l -> say("  ✓ %s", l));
        errors.forEach(e -> say("  ⚠ erro isolado e registrado → %s", e));

        section("Novo time quer reagir ao pagamento: antifraude");
        paid.subscribe("antifraude", e -> say("  ✓ antifraude analisou %s (%s)", e.orderId(), designpatterns.common.Console.brl(e.cents())));
        reset(false);
        service.pay("P-1003", "carla", 99_000);
        say("OrderService não mudou. Observadores: %s", paid.listenerNames());
    }

    static void scenario3_async() throws Exception {
        title("Cenário 3 — Síncrono × assíncrono: quanto o cliente espera");
        reset(false);
        EventPublisher<OrderPaid> sync = EventPublisher.sync((w, e) -> { });
        subscribeAll(sync);
        long t = System.nanoTime();
        new OrderService(sync).pay("P-2001", "davi", 10_000);
        say("Síncrono:    pay() retornou em %3d ms (esperou o SMTP)", ms(t));

        reset(false);
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            EventPublisher<OrderPaid> async = EventPublisher.async(pool, (w, e) -> { });
            subscribeAll(async);
            t = System.nanoTime();
            new OrderService(async).pay("P-2002", "eva", 10_000);
            say("Assíncrono:  pay() retornou em %3d ms", ms(t));
            say("  efeitos já visíveis nesse instante: %d de 4", Services.log.size());
            pool.shutdown();
            pool.awaitTermination(2, TimeUnit.SECONDS);
            say("  depois de esperar o pool:           %d de 4  (ordem não garantida)", Services.log.size());
        }
        say("O preço do assíncrono: sem ordem, sem 'já aconteceu', e se o processo cair o evento some.");
        say("Para não perder: outbox + fila (ver o 14 do caderno de system design).");
    }

    static void scenario4_lapsedListener() {
        title("Cenário 4 — Lapsed listener: o observador que ninguém remove");
        EventPublisher<OrderPaid> paid = EventPublisher.sync((w, e) -> { });
        AtomicInteger deliveries = new AtomicInteger();
        for (int i = 0; i < 1_000; i++) {
            // cada tela de "acompanhar pedido" aberta assina... e é fechada sem cancelar
            paid.subscribe("tela-" + i, e -> deliveries.incrementAndGet());
        }
        paid.publish(new OrderPaid("P-3001", "fabio", 1_000));
        say("Esquecendo de cancelar:  %,d observadores vivos, %,d entregas para telas já fechadas", paid.listenerCount(), deliveries.get());

        EventPublisher<OrderPaid> clean = EventPublisher.sync((w, e) -> { });
        for (int i = 0; i < 1_000; i++) {
            try (Subscription s = clean.subscribe("tela-" + i, e -> { })) {
                clean.publish(new OrderPaid("P-3002", "gabi", 1_000));
            }
        }
        say("Com try-with-resources:  %,d observadores vivos", clean.listenerCount());
        say("O sujeito segura uma referência forte para cada observador: nada é coletado pelo GC.");
    }

    static void scenario5_modern() throws Exception {
        title("Cenário 5 — Moderno: eventos selados e barramento tipado");
        EventBus<OrderEvent> bus = new EventBus<>();
        bus.on(OrderEvent.Paid.class, e -> say("  [fidelidade] +%d pontos para %s", e.cents() / 100, e.customer()));
        bus.on(OrderEvent.Shipped.class, e -> say("  [sms] seu pedido %s saiu: %s", e.orderId(), e.trackingCode()));
        bus.onAny(OrderEvent.class, e -> say("  [auditoria] %s", describe(e)));

        bus.publish(new OrderEvent.Paid("P-4001", "helena", 31_000));
        bus.publish(new OrderEvent.Shipped("P-4001", "BR123456789"));
        bus.publish(new OrderEvent.Cancelled("P-4002", "cliente desistiu"));

        section("No JDK: Flow + SubmissionPublisher (observer com backpressure)");
        try (SubmissionPublisher<String> pub = new SubmissionPublisher<>()) {
            AtomicInteger got = new AtomicInteger();
            var done = new java.util.concurrent.CountDownLatch(1);
            pub.subscribe(new Flow.Subscriber<>() {
                Flow.Subscription sub;
                public void onSubscribe(Flow.Subscription s) { sub = s; s.request(2); }
                public void onNext(String item) { if (got.incrementAndGet() % 2 == 0) sub.request(2); }
                public void onError(Throwable t) { done.countDown(); }
                public void onComplete() { done.countDown(); }
            });
            for (int i = 0; i < 10; i++) pub.submit("evento-" + i);
            pub.close();
            done.await(2, TimeUnit.SECONDS);
            say("  assinante pediu de 2 em 2 (request(n)) e recebeu %d eventos", got.get());
        }
    }

    static String describe(OrderEvent e) {
        return switch (e) {   // exaustivo: um evento novo na família quebra a compilação aqui
            case OrderEvent.Paid p -> p.orderId() + " pago por " + p.customer();
            case OrderEvent.Shipped s -> s.orderId() + " enviado";
            case OrderEvent.Cancelled c -> c.orderId() + " cancelado: " + c.reason();
        };
    }

    private static void subscribeAll(EventPublisher<OrderPaid> paid) {
        paid.subscribe("estoque", e -> Services.reserveStock(e.orderId()));
        paid.subscribe("e-mail", e -> Services.sendEmail(e.orderId(), e.cents()));
        paid.subscribe("analytics", e -> Services.trackAnalytics(e.orderId(), e.cents()));
        paid.subscribe("fidelidade", e -> Services.addLoyaltyPoints(e.customer(), e.cents()));
    }

    private static void reset(boolean analyticsDown) {
        Services.log.clear();
        Services.analyticsDown = analyticsDown;
    }

    private static long ms(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
