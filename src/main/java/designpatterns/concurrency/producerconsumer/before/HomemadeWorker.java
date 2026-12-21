package designpatterns.concurrency.producerconsumer.before;

import designpatterns.concurrency.producerconsumer.Job;

import java.util.function.Consumer;

/**
 * O consumidor da fila caseira: um laço infinito de take e processa. Não há como desligá-lo a não ser
 * interrompendo a thread, e uma exceção dentro do laço mata o consumidor sem ninguém ficar sabendo.
 */
public final class HomemadeWorker implements Runnable {

    private final HomemadeQueue queue;
    private final Consumer<Job> service;

    public HomemadeWorker(HomemadeQueue queue, Consumer<Job> service) {
        this.queue = queue;
        this.service = service;
    }

    @Override
    public void run() {
        try {
            while (true) {
                service.accept(queue.take());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();   // desligado por fora
        }
    }
}
