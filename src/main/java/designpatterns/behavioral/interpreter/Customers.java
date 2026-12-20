package designpatterns.behavioral.interpreter;

import java.util.List;
import java.util.Set;

/** Os quatro carrinhos usados em todos os cenários. */
public final class Customers {

    private Customers() {
    }

    public static final Cart ANA = new Cart("Ana", 15_000, 2, "SP", Set.of("livros"), true, false);
    public static final Cart BRUNO = new Cart("Bruno", 25_000, 1, "RJ", Set.of("games"), false, true);
    public static final Cart CARLA = new Cart("Carla", 42_000, 3, "AM", Set.of("games", "eletronicos"), false, false);
    public static final Cart DIEGO = new Cart("Diego", 32_000, 4, "SP", Set.of("eletronicos"), false, false);

    public static final List<Cart> ALL = List.of(ANA, BRUNO, CARLA, DIEGO);
}
