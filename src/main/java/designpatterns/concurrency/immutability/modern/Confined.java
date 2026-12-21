package designpatterns.concurrency.immutability.modern;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Confinamento: o que não é compartilhado não precisa de trava. Cada tarefa monta o próprio
 * carrinho e devolve só o resultado. E o que precisa ser compartilhado é imutável, como o
 * DateTimeFormatter (no lugar do SimpleDateFormat).
 *
 * ThreadLocal também confina, mas com virtual threads (milhões delas) cada uma ganha a sua cópia,
 * e o valor vaza se a thread de um pool for reaproveitada sem limpar. ScopedValue resolve isso,
 * mas ainda é preview no Java 21.
 */
public final class Confined {

    private Confined() {
    }

    /** Imutável e thread-safe: um só para a aplicação inteira. */
    public static final DateTimeFormatter DELIVERY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static String deliveryDate(LocalDate d) {
        return DELIVERY.format(d);
    }

    /** Um carrinho por tarefa, numa virtual thread cada; nada é lido nem escrito em conjunto. */
    public static long checkoutAll(int carts, long unitCents) throws InterruptedException, ExecutionException {
        List<Future<Long>> totals = new ArrayList<>();
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < carts; i++) {
                int items = 1 + i % 3;
                totals.add(exec.submit(() -> {
                    List<Long> cart = new ArrayList<>(); // confinado a esta tarefa
                    for (int j = 0; j < items; j++) {
                        cart.add(unitCents);
                    }
                    return cart.stream().mapToLong(Long::longValue).sum();
                }));
            }
        }
        long sum = 0;
        for (Future<Long> f : totals) {
            sum += f.get();
        }
        return sum;
    }
}
