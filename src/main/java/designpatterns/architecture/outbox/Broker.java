package designpatterns.architecture.outbox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Um broker de mensagens de mentira (pense num tópico do Kafka ou numa fila do RabbitMQ), com as três falhas
 * que importam aqui: fora do ar (não gravou), confirmação perdida (gravou, mas quem publicou recebe timeout)
 * e mensagem recusada de vez (grande demais). Entrega em ordem de chegada, pelo menos uma vez.
 */
public final class Broker {

    private final List<Message> queue = new ArrayList<>();
    private final Set<String> ackAlreadyLost = new HashSet<>();
    private final int maxPayloadBytes;
    private Predicate<Message> loseAckOnce = m -> false;
    private boolean available = true;
    private int accepted;
    private int delivered;

    public Broker() {
        this(Integer.MAX_VALUE);
    }

    public Broker(int maxPayloadBytes) {
        this.maxPayloadBytes = maxPayloadBytes;
    }

    /** Para as mensagens que passam no filtro, a 1ª confirmação se perde: o broker grava e o publish dá timeout. */
    public void loseAckOnceFor(Predicate<Message> filter) {
        loseAckOnce = filter;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void publish(Message m) {
        if (!available) {
            throw new BrokerUnavailable();
        }
        if (m.payload().length() > maxPayloadBytes) {
            throw new BrokerRejected("mensagem de " + m.payload().length() + " bytes, o limite é " + maxPayloadBytes);
        }
        queue.add(m);
        accepted++;
        if (loseAckOnce.test(m) && ackAlreadyLost.add(m.id())) {
            throw new BrokerTimeout(m.id());
        }
    }

    /** Entrega tudo o que está na fila, em ordem, para o consumidor. */
    public void drainTo(Consumer<Message> consumer) {
        List<Message> batch = new ArrayList<>(queue);
        queue.clear();
        for (Message m : batch) {
            delivered++;
            consumer.accept(m);
        }
    }

    /** Mensagens gravadas no tópico (cada cópia conta). */
    public int accepted() {
        return accepted;
    }

    public int delivered() {
        return delivered;
    }
}
