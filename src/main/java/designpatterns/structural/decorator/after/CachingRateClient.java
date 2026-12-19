package designpatterns.structural.decorator.after;

import designpatterns.structural.decorator.RateClient;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Cache com TTL. O relógio é injetado para a demo controlar o tempo. */
public final class CachingRateClient implements RateClient {

    private record Entry(double value, long expiresAt) {
    }

    private final RateClient inner;
    private final long ttlMs;
    private final LongSupplier clock;
    private final Map<String, Entry> cache = new HashMap<>();
    private int hits;
    private int misses;

    public CachingRateClient(RateClient inner, long ttlMs, LongSupplier clock) {
        this.inner = inner;
        this.ttlMs = ttlMs;
        this.clock = clock;
    }

    @Override
    public double rate(String currency) throws Exception {
        long now = clock.getAsLong();
        Entry e = cache.get(currency);
        if (e != null && e.expiresAt() > now) {
            hits++;
            return e.value();
        }
        misses++;
        double r = inner.rate(currency);
        cache.put(currency, new Entry(r, now + ttlMs));
        return r;
    }

    public String stats() {
        return hits + " hit(s), " + misses + " miss(es)";
    }
}
