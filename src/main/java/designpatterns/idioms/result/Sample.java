package designpatterns.idioms.result;

import designpatterns.idioms.result.CheckoutRequest.Line;

import java.util.List;
import java.util.Map;

/** Dados da demo: três produtos, dois cartões (como tokens do gateway) e os pedidos de cada cenário. */
public final class Sample {

    private Sample() {
    }

    /** Token do cartão final 1111: aprovado. */
    public static final String GOOD_CARD = "tok_final_1111";
    /** Token do cartão final 0002: o banco recusa por saldo insuficiente. */
    public static final String POOR_CARD = "tok_final_0002";

    public static final Map<String, Long> PRICES = Map.of("SKU-TEC", 34_990L, "SKU-MOU", 12_990L, "SKU-MON", 129_900L);

    /** Teclado 10, mouse 5, monitor esgotado. */
    public static Inventory inventory() {
        return new Inventory().put("SKU-TEC", 10).put("SKU-MOU", 5).put("SKU-MON", 0);
    }

    public static long total(List<Line> lines) {
        return lines.stream().mapToLong(l -> PRICES.get(l.sku()) * l.qty()).sum();
    }

    /** Teclado + mouse, R$ 479,80. */
    public static CheckoutRequest cart(String card) {
        return new CheckoutRequest("cliente-7", "01310-100", "Av. Paulista", "1000",
                List.of(new Line("SKU-TEC", 1), new Line("SKU-MOU", 1)), card);
    }

    public static CheckoutRequest monitor() {
        return cart(GOOD_CARD).withLines(List.of(new Line("SKU-MON", 1)));
    }

    /** O formulário com três problemas de uma vez: CEP, número e quantidade. */
    public static CheckoutRequest broken() {
        return cart(GOOD_CARD).withCep("0131-010").withNumber("")
                .withLines(List.of(new Line("SKU-TEC", 1), new Line("SKU-MOU", 0)));
    }
}
