package designpatterns.concurrency.futures.before;

import designpatterns.concurrency.futures.Analytics;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Antes: registra a visualização "em segundo plano" e esquece o futuro. Se der erro, ninguém fica sabendo. */
public final class ViewTracking {

    private final Analytics analytics;
    private final Executor pool;

    public ViewTracking(Analytics analytics, Executor pool) {
        this.analytics = analytics;
        this.pool = pool;
    }

    public void trackView(String sku) {
        CompletableFuture.runAsync(() -> analytics.trackView(sku), pool);   // a exceção fica guardada num futuro que ninguém lê
    }
}
