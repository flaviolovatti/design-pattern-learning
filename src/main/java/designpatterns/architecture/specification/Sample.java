package designpatterns.architecture.specification;

import static designpatterns.architecture.specification.Order.Status.EM_TRANSITO;
import static designpatterns.architecture.specification.Order.Status.ENTREGUE;

import java.time.LocalDate;
import java.util.List;

/** Sete pedidos e o "hoje" fixo, para que a demo dê sempre o mesmo resultado. */
public final class Sample {

    private Sample() {
    }

    public static final LocalDate TODAY = LocalDate.of(2026, 3, 20);

    private static LocalDate d(int month, int day) {
        return LocalDate.of(2026, month, day);
    }

    public static final List<Order> ORDERS = List.of(
            new Order("O-1", "Ana", false, "Fone sem fio", false, ENTREGUE, d(3, 8), d(3, 15), false),
            new Order("O-2", "Bruno", false, "Caneca personalizada", true, ENTREGUE, d(3, 11), d(3, 14), false),
            new Order("O-3", "Carla", false, "Geladeira", false, ENTREGUE, d(1, 5), d(1, 10), true),
            new Order("O-4", "Diego", false, "Mochila", false, ENTREGUE, d(3, 13), d(3, 14), false),
            new Order("O-5", "Elisa", false, "Livro", false, EM_TRANSITO, d(3, 18), null, false),
            new Order("O-6", "Fábio", true, "Cafeteira", false, ENTREGUE, d(2, 26), d(3, 1), false),
            new Order("O-7", "Gabi", false, "Camiseta personalizada", true, ENTREGUE, d(3, 10), d(3, 12), true));
}
