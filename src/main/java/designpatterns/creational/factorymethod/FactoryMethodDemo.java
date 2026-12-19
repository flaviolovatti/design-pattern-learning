package designpatterns.creational.factorymethod;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.creational.factorymethod.after.Notifier;
import designpatterns.creational.factorymethod.after.Notifiers;
import designpatterns.creational.factorymethod.after.PasswordResetService;
import designpatterns.creational.factorymethod.before.OrderShippedService;
import designpatterns.creational.factorymethod.modern.ChannelRegistry;
import designpatterns.creational.factorymethod.modern.Money;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Factory Method com notificações em 4 cenários.
 * Acompanhe a saída junto com docs/creational/06-factory-method.html.
 */
public class FactoryMethodDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_factoryMethod();
        scenario3_staticFactories();
        scenario4_registry();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: new + switch onde quer que se precise de um canal");
        Channel.RealWorld.sends = 0;
        var reset = new designpatterns.creational.factorymethod.before.PasswordResetService();
        say("\"Teste\" de redefinição de senha: reset.send(\"ana@x.com\", \"email\")");
        reset.send("ana@x.com", "email");
        say("  mensagens que saíram de verdade durante o teste: %d  ← o teste mandou e-mail real", Channel.RealWorld.sends);
        say("  não há como trocar o canal por um falso sem editar o serviço.");

        section("O switch copiado divergiu");
        reset.send("bruno", "push");
        say("  PasswordResetService aceita push.");
        try {
            new OrderShippedService().send("bruno", "push", "BR555");
        } catch (IllegalArgumentException e) {
            say("  OrderShippedService: 💥 %s   (o push foi adicionado num switch e não no outro)", e.getMessage());
        }
    }

    static void scenario2_factoryMethod() {
        title("Cenário 2 — Depois: o criador tem o algoritmo, a subclasse escolhe o produto");
        Channel.RealWorld.sends = 0;
        Notifiers.TestNotifier test = new Notifiers.TestNotifier();
        new PasswordResetService(test).send("ana@x.com");
        say("Teste com TestNotifier: mensagens reais = %d, capturadas pelo duble = %s", Channel.RealWorld.sends, test.fake.sent);
        say("A validação, a formatação e a auditoria da base rodaram de verdade: %s", test.audit);

        section("Cada criador concreto ajusta só o que é dele");
        String longText = "Promoção: " + "frete grátis em todo o site! ".repeat(8);
        for (Notifier n : List.<Notifier>of(new Notifiers.EmailNotifier(), new Notifiers.SmsNotifier(), new Notifiers.PushNotifier())) {
            n.send("carla", longText);
            say("  %-14s %s", n.getClass().getSimpleName(), n.audit.getFirst());
        }
        say("O SmsNotifier cortou o texto em 160 (format()); a base não tem nenhum if sobre canal.");

        section("A base protege suas regras para todo criador");
        try {
            new Notifiers.PushNotifier().send(" ", "oi");
        } catch (IllegalArgumentException e) {
            say("  send(\" \") em qualquer subclasse: %s", e.getMessage());
        }
    }

    static void scenario3_staticFactories() {
        title("Cenário 3 — Moderno (1): static factory methods com nome");
        say("Money.ofCents(1999)        = %s", Money.ofCents(1999));
        say("Money.ofReais(19.99)       = %s", Money.ofReais(19.99));
        say("Money.parse(\"R$ 1.234,50\") = %s", Money.parse("R$ 1.234,50"));
        say("Três jeitos de criar, três nomes. Com construtores seriam três new Money(...) indistinguíveis.");

        section("Podem devolver instâncias já existentes");
        say("Money.ofCents(0) == Money.ZERO:              %s", Money.ofCents(0) == Money.ZERO);
        say("Money.ofCents(500) == Money.ofCents(500):    %s  (cache, como Integer.valueOf)", Money.ofCents(500) == Money.ofCents(500));
        say("Money.ofCents(50000) == Money.ofCents(50000): %s (fora do cache: compare com equals)", Money.ofCents(50_000) == Money.ofCents(50_000));
        Integer a = 127, b = 127, c = 128, d = 128;
        say("No JDK: Integer 127 == 127 → %s, 128 == 128 → %s. É o mesmo truque, e a mesma armadilha.", a == b, c == d);

        section("E podem recusar antes de criar");
        try {
            Money.parse("19,999");
        } catch (ArithmeticException e) {
            say("Money.parse(\"19,999\"): recusado (%s)", e.getMessage());
        }
    }

    static void scenario4_registry() {
        title("Cenário 4 — Moderno (2): registro de Suppliers no lugar de subclasses");
        ChannelRegistry registry = ChannelRegistry.defaults();
        say("Canais registrados: %s", registry.ids());
        Channel ch = registry.create("sms");
        say("create(\"sms\") devolveu um Channel (%s). O chamador só conhece a interface.", ch.name());

        section("Canal novo (WhatsApp) = uma linha de registro, nenhum serviço alterado");
        registry.register("whatsapp", () -> new Channel() {
            public String name() { return "WhatsApp"; }
            public void deliver(String to, String text) { Channel.RealWorld.sends++; }
        });
        say("Canais registrados: %s → create(\"whatsapp\").name() = %s", registry.ids(), registry.create("whatsapp").name());
        try {
            registry.create("pombo");
        } catch (IllegalArgumentException e) {
            say("create(\"pombo\"): %s", e.getMessage());
        }
        say("Subclasse (GoF) quando a criação é um passo de um algoritmo da base; Supplier quando só se quer criar.");
    }
}
