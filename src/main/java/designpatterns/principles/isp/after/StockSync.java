package designpatterns.principles.isp.after;

/** Papel: receber o estoque da loja. */
public interface StockSync {

    void syncStock(String sku, int qty);
}
