package designpatterns.concurrency.producerconsumer;

/**
 * Um trabalho assíncrono gerado pelo checkout. Cada pedido gera três: o e-mail de confirmação,
 * a nota fiscal e a atualização do índice de busca. A latência é a do serviço externo que cada um chama.
 */
public record Job(long orderId, Kind kind) {

    public enum Kind {
        EMAIL(800), INVOICE(1_200), SEARCH(300);

        /** Latência do serviço externo, em milissegundos. */
        public final int latencyMs;

        Kind(int latencyMs) {
            this.latencyMs = latencyMs;
        }
    }

    /** Os três trabalhos de um pedido, sempre nesta ordem. */
    public static Job[] of(long orderId) {
        return new Job[] { new Job(orderId, Kind.EMAIL), new Job(orderId, Kind.INVOICE), new Job(orderId, Kind.SEARCH) };
    }

    @Override
    public String toString() {
        return kind + "#" + orderId;
    }
}
