package designpatterns.structural.bridge;

import java.util.List;

/** Os dados dos relatórios. Um nome de produto traz HTML de propósito, cadastrado por um vendedor malicioso. */
public final class Data {

    private Data() {
    }

    public record Sale(String region, long cents) { }

    public record StockItem(String sku, String name, int units) { }

    public static final List<Sale> SALES = List.of(new Sale("Sudeste", 1_250_000), new Sale("Sul", 480_000), new Sale("Nordeste", 390_000));

    public static final List<StockItem> STOCK = List.of(
            new StockItem("FONE-01", "Fone Bluetooth", 5),
            new StockItem("CABO-02", "Cabo <script>alert(1)</script>", 50));
}
