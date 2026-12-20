package designpatterns.behavioral.chainofresponsibility;

import static designpatterns.behavioral.chainofresponsibility.RefundRequest.Tier.REGULAR;
import static designpatterns.behavioral.chainofresponsibility.RefundRequest.Tier.VIP;

import java.util.List;

/** Os pedidos de exemplo, escolhidos para que cada um seja decidido por um elo diferente. */
public final class Requests {

    private Requests() {
    }

    public static final RefundRequest ANA = new RefundRequest("Ana", REGULAR, 7_990, true, 0, false);
    public static final RefundRequest BRUNO = new RefundRequest("Bruno", REGULAR, 34_900, true, 1, false);
    public static final RefundRequest CARLA = new RefundRequest("Carla", VIP, 89_900, true, 0, false);
    /** VIP, mas com a conta marcada pelo antifraude. É o pedido que expõe o bug do "antes". */
    public static final RefundRequest DIEGO = new RefundRequest("Diego", VIP, 90_000, true, 0, true);
    public static final RefundRequest ELISA = new RefundRequest("Elisa", REGULAR, 179_900, true, 0, false);
    public static final RefundRequest FABIO = new RefundRequest("Fábio", REGULAR, 450_000, true, 0, false);
    public static final RefundRequest GABI = new RefundRequest("Gabi", REGULAR, 320_000, false, 0, false);
    /** Valor pequeno, mas é o quarto pedido em 30 dias. */
    public static final RefundRequest HUGO = new RefundRequest("Hugo", REGULAR, 6_000, true, 4, false);

    public static final List<RefundRequest> ALL = List.of(ANA, BRUNO, CARLA, DIEGO, ELISA, FABIO, GABI, HUGO);
}
