package designpatterns.behavioral.state;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.state.after.Order;
import designpatterns.behavioral.state.modern.OrderStatus;
import designpatterns.behavioral.state.modern.OrderStatus.Event;

import java.util.List;
import java.util.Locale;

/**
 * Demo do State com o ciclo de vida de um pedido em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/05-state.html.
 */
public class StateDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_newRequirement();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: enum + ifs em cada método");
        var o = new designpatterns.behavioral.state.before.Order();
        o.pay("PAY-77");
        o.ship("BR555");
        say("pedido %s, rastreio %s", o.status(), o.trackingCode());
        o.cancel("cliente desistiu");
        say("cancel() no pedido ENVIADO foi aceito → status %s", o.status());
        o.effects.forEach(e -> say("  efeito: %s", e));
        say("💥 O produto está no caminhão e o dinheiro já voltou. O if de cancel() esqueceu um estado.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: um objeto por estado, o contexto só delega");
        Order o = new Order();
        o.onTransition(t -> say("  %s", t));
        o.pay("PAY-77");
        o.ship("BR555");
        try {
            o.cancel("cliente desistiu");
        } catch (IllegalStateException e) {
            say("  ✗ %s   (Shipped não sobrescreve cancel: a recusa é o padrão)", e.getMessage());
        }
        o.deliver();
        say("estado final: %s", o.state());
        o.effects().forEach(e -> say("  efeito: %s", e));

        section("Cancelar em cada estado: a mesma ação, comportamentos diferentes");
        for (String until : List.of("NOVO", "PAGO")) {
            Order x = new Order();
            if (until.equals("PAGO")) x.pay("PAY-88");
            x.cancel("estoque acabou");
            say("cancel() em %-5s → %s", until, x.effects());
        }
    }

    static void scenario3_newRequirement() {
        title("Cenário 3 — Requisito novo: devolução depois de entregue");
        Order o = new Order();
        o.onTransition(t -> say("  %s", t));
        o.pay("PAY-99");
        o.ship("BR777");
        o.deliver();
        o.requestReturn("tamanho errado");
        o.deliver();
        o.effects().forEach(e -> say("  efeito: %s", e));
        say("Mudou: 1 record novo (Returning) e 1 método em Delivered. Os outros estados nem foram abertos.");
        say("No 'antes', seriam 5 métodos a revisar, mais um valor no enum e um if em cada um.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: estados selados e a tabela de transição num switch");
        OrderStatus s = new OrderStatus.Created();
        for (Event e : List.of(new Event.Pay("PAY-11"), new Event.Ship("BR111"), new Event.Cancel("arrependimento"))) {
            try {
                OrderStatus next = OrderStatus.next(s, e);
                say("%-38s + %-30s → %s", s, e, next);
                s = next;
            } catch (IllegalStateException ex) {
                say("%-38s + %-30s → ✗ %s", s, e, ex.getMessage());
            }
            say("   cliente vê: %s", OrderStatus.customerMessage(s));
        }
        say("Repare: trackingCode só existe em Shipped. Não há campo null esperando o estado certo.");
    }
}
