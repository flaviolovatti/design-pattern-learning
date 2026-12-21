package designpatterns.principles.isp.modern;

import designpatterns.principles.isp.Backoffice;
import designpatterns.principles.isp.MarketOrder;
import designpatterns.principles.isp.MarketplaceApi;
import designpatterns.principles.isp.ReturnRequest;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

/**
 * Moderno: cada papel é um record de funções, e o conjunto de papéis é selado.
 * Um canal é um nome e a lista das capacidades que ele tem de verdade; um fake é um record com lambdas.
 */
public final class Channels {

    private Channels() {
    }

    public sealed interface Capability permits Catalog, Stock, Orders, Returns, Ads, Payouts { }

    public record Catalog(Consumer<List<String>> publish, BiConsumer<String, Long> updatePrice) implements Capability { }

    public record Stock(BiConsumer<String, Integer> sync) implements Capability { }

    public record Orders(Supplier<List<MarketOrder>> pull, BiConsumer<String, String> confirm, Consumer<String> cancel) implements Capability { }

    public record Returns(Supplier<List<ReturnRequest>> pending, Consumer<ReturnRequest> refund) implements Capability { }

    public record Ads(BiConsumer<String, Long> createCampaign, Function<String, String> report) implements Capability { }

    public record Payouts(ToLongFunction<String> statement) implements Capability { }

    public record Channel(String name, List<Capability> capabilities) {

        public Channel {
            capabilities = List.copyOf(capabilities);
        }

        public <C extends Capability> Optional<C> get(Class<C> type) {
            return capabilities.stream().filter(type::isInstance).map(type::cast).findFirst();
        }
    }

    // ---------- os canais ----------

    public static Channel megaMarket(MarketplaceApi api) {
        return new Channel("MegaMarket", List.of(
                new Catalog(skus -> api.call("PUT /items (" + skus.size() + ")"), (sku, c) -> api.call("PUT /items/" + sku + "/price")),
                new Stock((sku, q) -> api.call("PUT /items/" + sku + "/stock")),
                new Orders(api::listOrders, (id, t) -> api.call("POST /orders/" + id + "/shipment"), id -> api.call("POST /orders/" + id + "/cancel")),
                new Returns(api::listClaims, api::refund),
                new Ads((n, b) -> api.call("POST /ads/campaigns"), n -> { api.call("GET /ads/campaigns/" + n); return "ok"; }),
                new Payouts(m -> { api.call("GET /payouts/" + m); return 1_874_300; })));
    }

    public static Channel feiraLocal(MarketplaceApi api) {
        return new Channel("FeiraLocal", List.of(
                new Catalog(skus -> api.call("POST /produtos (" + skus.size() + ")"), (sku, c) -> api.call("PATCH /produtos/" + sku)),
                new Stock((sku, q) -> api.call("PATCH /produtos/" + sku + "/estoque")),
                new Orders(api::listOrders, (id, t) -> api.call("POST /pedidos/" + id + "/envio"), id -> api.call("POST /pedidos/" + id + "/cancelar"))));
    }

    public static Channel vitrine(MarketplaceApi api) {
        return new Channel("Vitrine", List.of(
                new Catalog(skus -> api.call("POST /feed (" + skus.size() + ")"), (sku, c) -> api.call("POST /feed/" + sku))));
    }

    // ---------- os clientes ----------

    /** O job de devoluções: pattern matching na capacidade, e o canal sem Returns simplesmente não entra. */
    public static int runReturns(List<Channel> channels, Backoffice backoffice) {
        int n = 0;
        for (Channel c : channels) {
            for (Capability cap : c.capabilities()) {
                if (cap instanceof Returns(var pending, var refund)) {
                    for (ReturnRequest r : pending.get()) {
                        refund.accept(r);
                        backoffice.markRefunded(r);
                        n++;
                    }
                }
            }
        }
        return n;
    }

    public static int importOrders(Orders orders) {
        int n = 0;
        for (MarketOrder o : orders.pull().get()) {
            orders.confirm().accept(o.id(), "BR" + o.id().hashCode());
            n++;
        }
        return n;
    }

    /** Switch exaustivo: um papel novo no sealed faz este método parar de compilar até ser tratado. */
    public static String describe(Capability cap) {
        return switch (cap) {
            case Catalog c -> "catálogo";
            case Stock s -> "estoque";
            case Orders o -> "pedidos";
            case Returns r -> "devoluções";
            case Ads a -> "anúncios";
            case Payouts p -> "repasse";
        };
    }

    /** Quantas funções o cliente de cada papel enxerga: o número de componentes do record. */
    public static int functionsOf(Class<? extends Record> capability) {
        return capability.getRecordComponents().length;
    }
}
