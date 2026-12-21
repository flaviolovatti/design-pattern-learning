package designpatterns.concurrency.futures.after;

import designpatterns.concurrency.futures.Analytics;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Depois: o fire-and-forget continua, mas o futuro tem um observador que registra a falha. */
public final class ViewTracking {

    private final Analytics analytics;
    private final Executor pool;

    public ViewTracking(Analytics analytics, Executor pool) {
        this.analytics = analytics;
        this.pool = pool;
    }

    public CompletableFuture<Void> trackView(String sku) {
        return CompletableFuture.runAsync(() -> analytics.trackView(sku), pool)
                .whenComplete((v, e) -> {
                    if (e != null) {
                        analytics.logError("trackView(" + sku + ") falhou: " + e.getCause().getMessage());
                    }
                });
    }
}
