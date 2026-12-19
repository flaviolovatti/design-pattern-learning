package designpatterns.structural.decorator.after;

import designpatterns.structural.decorator.RateClient;

import java.util.ArrayList;
import java.util.List;

/** Mede a latência do que está dentro dele. O que ele mede depende de onde ele está na pilha. */
public final class TimingRateClient implements RateClient {

    private final RateClient inner;
    private final List<Long> samplesMs = new ArrayList<>();

    public TimingRateClient(RateClient inner) {
        this.inner = inner;
    }

    @Override
    public double rate(String currency) throws Exception {
        long t = System.nanoTime();
        try {
            return inner.rate(currency);
        } finally {
            samplesMs.add((System.nanoTime() - t) / 1_000_000);
        }
    }

    public List<Long> samplesMs() {
        return samplesMs;
    }

    public double averageMs() {
        return samplesMs.stream().mapToLong(Long::longValue).average().orElse(0);
    }
}
