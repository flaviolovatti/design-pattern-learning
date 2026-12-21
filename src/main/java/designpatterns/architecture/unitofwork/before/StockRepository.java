package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;

import java.util.Map;

/** Baixa o estoque de um SKU: lê a linha e grava a quantidade nova, na hora. */
public final class StockRepository {

    private final Database db;

    public StockRepository(Database db) {
        this.db = db;
    }

    public void decrement(String sku, int qty) {
        int current = (Integer) db.find("stock", sku).orElseThrow().get("qty");
        db.update("stock", sku, Map.of("qty", current - qty));
    }
}
