package designpatterns.architecture.acl.modern;

import designpatterns.architecture.acl.Sample.Feature;
import designpatterns.architecture.acl.Sample.Request;
import designpatterns.architecture.acl.modern.Acl.Order;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Moderno: o roteamento do Strangler como dado (uma lista de regras) transformado numa
 * Function&lt;Request, Route&gt;, e a comparação do modo sombra como um tipo selado.
 */
public final class Routing {

    private Routing() {
    }

    public enum Route { LEGACY, NEW }

    /** "Esta funcionalidade, para esta fatia de clientes, vai para o novo." A primeira regra que casa vence. */
    public record Rule(Feature feature, int fromBucket, int toBucket, Route route) {
        boolean matches(Request r) {
            int b = bucket(r.customer());
            return r.feature() == feature && b >= fromBucket && b < toBucket;
        }
    }

    public static int bucket(String customer) {
        return Math.floorMod(customer.hashCode() * 0x9E3779B1, 100);
    }

    /** As regras viram a função de roteamento; o que nenhuma regra pega fica no legado. */
    public static Function<Request, Route> router(List<Rule> rules) {
        return r -> rules.stream().filter(rule -> rule.matches(r)).map(Rule::route).findFirst().orElse(Route.LEGACY);
    }

    /** O resultado de comparar a resposta do legado com a do novo. */
    public sealed interface Comparison permits Same, Diverged, Missing {
    }

    public record Same(String id) implements Comparison { }

    public record Diverged(String id, String field, String legacy, String fresh) implements Comparison { }

    public record Missing(String id) implements Comparison { }

    public static Comparison compare(Order legacy, Optional<Order> fresh) {
        if (fresh.isEmpty()) {
            return new Missing(legacy.id());
        }
        Order n = fresh.get();
        if (!legacy.total().equals(n.total())) {
            return new Diverged(legacy.id(), "total", legacy.total().toString(), n.total().toString());
        }
        if (legacy.status() != n.status()) {
            return new Diverged(legacy.id(), "status", legacy.status().name(), n.status().name());
        }
        return new Same(legacy.id());
    }
}
