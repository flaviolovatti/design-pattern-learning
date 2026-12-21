package designpatterns.principles.ocp;

import designpatterns.principles.ocp.Cart.Item;

import java.util.List;
import java.util.Map;

/**
 * Os cinco pedidos da demo e os totais que o financeiro conferiu à mão,
 * com as campanhas de sempre e com a campanha progressiva da Black Friday.
 */
public final class Sample {

    private Sample() {
    }

    public static final Item CAMISETA = new Item("CAM-01", "camiseta básica", "MODA", 1, 5_990);

    public static List<Cart> carts() {
        return List.of(
                new Cart("P-501", "3 camisetas", List.of(withQty(CAMISETA, 3)), 2_490),
                new Cart("P-502", "fone bluetooth", List.of(new Item("FON-02", "fone bluetooth", "ELETRONICOS", 1, 34_900)), 1_990),
                new Cart("P-503", "notebook + mouse", List.of(
                        new Item("NTB-03", "notebook", "ELETRONICOS", 1, 399_900),
                        new Item("MOU-04", "mouse", "ELETRONICOS", 1, 8_990)), 3_990),
                new Cart("P-504", "caneca", List.of(new Item("CAN-05", "caneca", "CASA", 1, 3_990)), 1_490),
                new Cart("P-505", "2 camisetas + tênis", List.of(
                        withQty(CAMISETA, 2),
                        new Item("TEN-06", "tênis", "MODA", 1, 29_990)), 2_490));
    }

    /** Totais esperados com as quatro campanhas de sempre. */
    public static final Map<String, Long> EXPECTED_V1 = Map.of(
            "P-501", 14_470L, "P-502", 31_410L, "P-503", 365_001L, "P-504", 5_480L, "P-505", 38_970L);

    /** Totais esperados na Black Friday: as quatro de sempre mais a progressiva (5% acima de R$ 500, 10% acima de R$ 1.000). */
    public static final Map<String, Long> EXPECTED_BLACK_FRIDAY = Map.of(
            "P-501", 14_470L, "P-502", 31_410L, "P-503", 328_201L, "P-504", 5_480L, "P-505", 38_970L);

    private static Item withQty(Item i, int qty) {
        return new Item(i.sku(), i.name(), i.category(), qty, i.unitCents());
    }
}
