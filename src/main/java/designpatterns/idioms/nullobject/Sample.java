package designpatterns.idioms.nullobject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Os dados do dia, iguais para as três versões: 200 pedidos, 37 clientes cadastrados, dois cupons
 * e a tabela de frete por região. As ausências são de propósito:
 * <ul>
 *   <li>50 pedidos de visitante (sem cliente);</li>
 *   <li>a maioria dos pedidos sem cupom;</li>
 *   <li>13 dos 37 clientes cadastrados não participam do programa de fidelidade;</li>
 *   <li>8 pedidos para o AM, onde a loja ainda não tem transportadora.</li>
 * </ul>
 */
public final class Sample {

    private Sample() {
    }

    /** Um pedido como chega ao checkout: cliente e cupom podem faltar. */
    public record OrderData(String id, String customerId, String couponCode, String region, long subtotalCents) {
    }

    /** Cupom no cadastro: percentual ou valor fixo. */
    public record CouponData(String code, int percent, long fixedCents) {
    }

    /** Cliente no cadastro: {@code points < 0} quer dizer que não participa da fidelidade. */
    public record CustomerData(String id, String name, long points) {
        public boolean member() {
            return points >= 0;
        }
    }

    public static final int CUSTOMERS = 37;
    /** O que custa mandar um pedido para o AM por um courier avulso, quando a loja não cobrou frete nenhum. */
    public static final long MANUAL_SHIPPING_CENTS = 6_490;

    public static final Map<String, CouponData> COUPONS = Map.of(
            "DEZ", new CouponData("DEZ", 10, 0),
            "VINTE", new CouponData("VINTE", 0, 2_000));

    public static final Map<String, Long> RATES = rates();

    private static Map<String, Long> rates() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("SP", 1_290L);
        m.put("RJ", 1_590L);
        m.put("MG", 1_490L);
        m.put("PR", 1_690L);
        m.put("RS", 1_890L);
        m.put("BA", 2_190L);
        return m;   // AM fica de fora: não há transportadora
    }

    private static final String[] REGIONS = {"SP", "RJ", "MG", "PR", "RS", "BA"};

    public static List<OrderData> orders() {
        List<OrderData> out = new ArrayList<>();
        for (int i = 1; i <= 200; i++) {
            String customer = i % 4 == 0 ? null : "C-" + (i % CUSTOMERS);
            String coupon = i % 5 == 0 ? "DEZ" : i % 7 == 0 ? "VINTE" : null;
            String region = i % 25 == 0 ? "AM" : REGIONS[i % REGIONS.length];
            long subtotal = 5_000 + (i * 7_919L) % 45_000;
            out.add(new OrderData("P-" + (4000 + i), customer, coupon, region, subtotal));
        }
        return out;
    }

    public static List<CustomerData> customers() {
        List<CustomerData> out = new ArrayList<>();
        for (int n = 0; n < CUSTOMERS; n++) {
            out.add(new CustomerData("C-" + n, "Cliente " + n, n % 3 == 0 ? -1 : 100 + n * 37L));
        }
        return out;
    }
}
