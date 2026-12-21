package designpatterns.idioms.executearound;

import java.time.Month;
import java.util.ArrayList;
import java.util.List;

/**
 * Dados da demo: 60 pedidos (P-7001 a P-7060) em 6 regiões, novembro e dezembro.
 * A cada 3 pedidos um ENVIADO (não pode ser cancelado), a cada 7 um CANCELADO, o resto PAGO.
 * O P-7013 está sem cliente: a exportação tropeça nele.
 */
public final class Sample {

    private Sample() {
    }

    public enum Status { PAGO, ENVIADO, CANCELADO }

    public record Order(String id, String customer, String region, Month month, Status status, long amountCents) { }

    public static final List<String> REGIONS = List.of("SP", "RJ", "MG", "RS", "PR", "BA");

    public static List<Order> orders() {
        List<Order> out = new ArrayList<>();
        for (int i = 1; i <= 60; i++) {
            Status status = i % 7 == 0 ? Status.CANCELADO : i % 3 == 0 ? Status.ENVIADO : Status.PAGO;
            out.add(new Order("P-" + (7000 + i), i == 13 ? null : "cliente-" + (i % 9 + 1), REGIONS.get(i % 6),
                    i % 4 == 0 ? Month.NOVEMBER : Month.DECEMBER, status, 5_000 + (i * 7_919L) % 45_000));
        }
        return out;
    }

    /** O banco da loja já populado com esses pedidos e com o estoque dos centros de distribuição. */
    public static Store store() {
        Store s = new Store();
        orders().forEach(o -> s.putOrder(o.id(), o.status()));
        s.putStock("CD-SP", 100, true);
        s.putStock("CD-RJ", 40, true);
        s.putStock("CD-MG", 30, true);
        s.putStock("CD-PE", 0, false);   // desativado em novembro
        return s;
    }
}
