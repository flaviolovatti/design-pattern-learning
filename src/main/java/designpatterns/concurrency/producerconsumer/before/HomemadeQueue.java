package designpatterns.concurrency.producerconsumer.before;

import designpatterns.concurrency.producerconsumer.Job;

import java.util.ArrayList;
import java.util.List;

/**
 * Antes (b) e (c): a fila escrita à mão com {@code synchronized}, {@code wait} e {@code notifyAll}.
 * Dois defeitos clássicos: o {@code if} em vez de {@code while} antes do {@code wait}, e nenhum limite de tamanho.
 */
public final class HomemadeQueue {

    private final List<Job> items = new ArrayList<>();
    private int peak;

    public synchronized void put(Job job) {
        items.add(job);                 // sem limite: se o consumidor for mais lento, a lista só cresce
        peak = Math.max(peak, items.size());
        notifyAll();
    }

    public synchronized Job take() throws InterruptedException {
        if (items.isEmpty()) {          // 💥 deveria ser while: quem acorda não confere de novo se ainda há item
            wait();
        }
        return items.removeFirst();     // com a lista vazia: NoSuchElementException
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized int peak() {
        return peak;
    }
}
