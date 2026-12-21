package designpatterns.principles.dip.modern;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Config;
import designpatterns.principles.dip.CorreiosHttpClient;
import designpatterns.principles.dip.JadlogApi;
import designpatterns.principles.dip.Promise;
import designpatterns.principles.dip.ServerClock;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

/**
 * Moderno: a dependência é uma função ({@link Quotes}), o resultado da cotação é selado,
 * as dependências viajam num record e a montagem é feita à mão, sem contêiner.
 */
public final class Shipping {

    private Shipping() {
    }

    public static final LocalTime CUTOFF = LocalTime.of(14, 0);
    public static final long FREE_SHIPPING_CENTS = 29_900;
    public static final long FIXED_TABLE_CENTS = 3_490;

    public record Request(String cep, int weightGrams) { }

    public sealed interface QuoteResult permits Quoted, Unavailable { }

    public record Quoted(long cents, String carrier) implements QuoteResult { }

    public record Unavailable(String carrier, String reason) implements QuoteResult { }

    /** A porta do domínio: uma função de pedido de cotação para resultado. Um teste a implementa com uma lambda. */
    @FunctionalInterface
    public interface Quotes extends Function<Request, QuoteResult> { }

    /** Tudo o que a regra precisa do mundo, num record. */
    public record Deps(Clock clock, Quotes quotes) { }

    /** A regra: uma função das dependências e do carrinho. */
    public static Promise promise(Deps deps, Cart cart) {
        LocalDateTime now = LocalDateTime.now(deps.clock());
        boolean today = now.toLocalTime().isBefore(CUTOFF);
        var shipDate = today ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        if (cart.totalCents() >= FREE_SHIPPING_CENTS) {
            return new Promise(shipDate, today, 0, "frete grátis");
        }
        return switch (deps.quotes().apply(new Request(cart.cep(), cart.weightGrams()))) {
            case Quoted(long cents, String carrier) -> new Promise(shipDate, today, cents, carrier);
            case Unavailable u -> new Promise(shipDate, today, FIXED_TABLE_CENTS, "tabela fixa");
        };
    }

    // ---------- adaptadores: lambdas na borda ----------

    public static Quotes correios(CorreiosHttpClient client) {
        return req -> {
            try {
                return new Quoted(client.cotar(req.cep(), req.weightGrams()).valorCentavos(), "Correios");
            } catch (CorreiosHttpClient.CorreiosTimeout e) {
                return new Unavailable("Correios", e.getMessage());
            }
        };
    }

    public static Quotes jadlog(JadlogApi api) {
        return req -> {
            JadlogApi.Response r = api.quote(new JadlogApi.Request(req.cep().replace("-", ""), req.weightGrams() / 1000.0));
            return new Quoted(new BigDecimal(r.price().replace(",", ".")).movePointRight(2).longValueExact(), "Jadlog");
        };
    }

    /** Combinação que só existe porque a dependência é uma função: cota nas duas e fica com a mais barata. */
    public static Quotes cheapest(Quotes a, Quotes b) {
        return req -> {
            QuoteResult ra = a.apply(req);
            QuoteResult rb = b.apply(req);
            if (ra instanceof Quoted qa && rb instanceof Quoted qb) {
                return qa.cents() <= qb.cents() ? qa : qb;
            }
            return ra instanceof Quoted ? ra : rb;
        };
    }

    /** A composition root, à mão. */
    public static Deps production(String carrier) {
        Quotes c = correios(new CorreiosHttpClient(Config.CORREIOS_URL, Config.CORREIOS_TOKEN));
        Quotes j = jadlog(new JadlogApi(Config.JADLOG_KEY));
        Quotes chosen = switch (carrier) {
            case "correios" -> c;
            case "jadlog" -> j;
            case "mais-barata" -> cheapest(c, j);
            default -> throw new IllegalArgumentException("transportadora desconhecida: " + carrier);
        };
        return new Deps(ServerClock.clock(), chosen);   // em produção: Clock.system(ZONE)
    }
}
