package designpatterns.behavioral.visitor.modern;

import static designpatterns.common.Console.brl;

import designpatterns.behavioral.visitor.modern.Item.Digital;
import designpatterns.behavioral.visitor.modern.Item.GiftCard;
import designpatterns.behavioral.visitor.modern.Item.Physical;
import designpatterns.behavioral.visitor.modern.Item.Service;
import designpatterns.behavioral.visitor.modern.Item.Subscription;

import java.util.List;

/**
 * Cada operação é uma função com um switch exaustivo sobre Item. Nenhum case default:
 * se um record entrar no sealed, cada switch daqui deixa de compilar, como os visitantes do after.
 */
public final class Orders {

    private Orders() {
    }

    public static long tax(Item item) {
        return switch (item) {
            case Physical p -> p.priceCents() * 18 / 100;
            case Subscription s -> s.priceCents() * 18 / 100;
            case Digital d -> d.priceCents() * 5 / 100;
            case Service s -> s.priceCents() * 5 / 100;
            case GiftCard g -> 0;
        };
    }

    public static int boxWeight(Item item) {
        return switch (item) {
            case Physical(var name, var price, int grams) -> grams;
            case Subscription(var name, var price, var months, int grams) -> grams;
            case Digital d -> 0;
            case Service s -> 0;
            case GiftCard g -> 0;
        };
    }

    /** Com guarda: item de 10 kg ou mais vai por transportadora, sem mudar o tipo nem criar visitante. */
    public static String emailLine(Item item) {
        return switch (item) {
            case Physical p when p.weightGrams() >= 10_000 -> p.name() + ": entrega agendada por transportadora (até 7 dias úteis)";
            case Physical p -> p.name() + ": chega em até 5 dias úteis";
            case Digital d -> d.name() + ": link de acesso enviado para o seu e-mail";
            case Service(var name, var price, int hours) -> name + ": o técnico vai ligar para agendar (" + hours + " h)";
            case GiftCard(long cents) -> "Vale-presente de " + brl(cents) + ": código enviado ao presenteado";
            case Subscription s -> s.name() + ": 1ª caixa em até 5 dias úteis, renova todo mês (" + s.months() + " meses)";
        };
    }

    public static long points(Item item) {
        return switch (item) {
            case Digital d -> d.priceCents() / 100 * 2;
            case GiftCard g -> 0;
            case Physical p -> p.priceCents() / 100;
            case Service s -> s.priceCents() / 100;
            case Subscription s -> s.priceCents() / 100;
        };
    }

    public static long totalTax(List<Item> items) {
        return items.stream().mapToLong(Orders::tax).sum();
    }

    public static int totalWeight(List<Item> items) {
        return items.stream().mapToInt(Orders::boxWeight).sum();
    }

    public static long totalPoints(List<Item> items) {
        return items.stream().mapToLong(Orders::points).sum();
    }
}
