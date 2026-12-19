package designpatterns.structural.decorator.before;

import designpatterns.structural.decorator.RemoteRateApi;

import java.util.HashMap;
import java.util.Map;

/**
 * Cache + retry. O nome já denuncia: a classe existe só para uma combinação.
 * Um {@code CachingRateClient} sem retry teria de duplicar este código, porque Java não tem herança múltipla.
 */
public class CachingRetryingRateClient extends RetryingRateClient {

    private final Map<String, Double> cache = new HashMap<>();

    public CachingRetryingRateClient(RemoteRateApi api) {
        super(api);
    }

    @Override
    public double rate(String currency) throws Exception {
        Double hit = cache.get(currency);
        if (hit != null) return hit;
        double r = super.rate(currency);
        cache.put(currency, r);
        return r;
    }
}
