package designpatterns.principles.isp;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Sonda: chama cada método de uma interface numa implementação nova e classifica o que aconteceu.
 * REAL se o método falou com a API do marketplace, SILENT se voltou sem fazer nada, THROWS se lançou.
 */
public final class Probe {

    private Probe() {
    }

    public enum Kind { REAL, SILENT, THROWS }

    public record Result(String method, Kind kind) { }

    public static List<Result> run(Class<?> iface, Function<MarketplaceApi, ?> factory) {
        List<Method> methods = new ArrayList<>(Arrays.asList(iface.getMethods()));
        methods.sort(Comparator.comparing(Method::getName));
        List<Result> out = new ArrayList<>();
        for (Method m : methods) {
            MarketplaceApi api = new MarketplaceApi("sonda");
            Object impl = factory.apply(api);
            Kind kind;
            try {
                m.invoke(impl, args(m));
                kind = api.callCount() > 0 ? Kind.REAL : Kind.SILENT;
            } catch (InvocationTargetException e) {
                kind = Kind.THROWS;
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
            out.add(new Result(m.getName(), kind));
        }
        return out;
    }

    public static long count(List<Result> results, Kind kind) {
        return results.stream().filter(r -> r.kind() == kind).count();
    }

    private static Object[] args(Method m) {
        return Arrays.stream(m.getParameterTypes()).map(Probe::arg).toArray();
    }

    private static Object arg(Class<?> type) {
        if (type == String.class) return "sonda";
        if (type == long.class) return 1L;
        if (type == int.class) return 1;
        if (type == List.class) return List.of("SKU-1");
        if (type == ReturnRequest.class) return Sample.probeClaim();
        throw new IllegalArgumentException("sem valor de sonda para " + type);
    }
}
