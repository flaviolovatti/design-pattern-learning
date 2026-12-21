package designpatterns.architecture.datamapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Popula a tabela products no esquema v1: preço e custo em reais (double), físico e digital na mesma tabela,
 * com as colunas que não se aplicam nulas (estoque e peso no digital, link de download no físico).
 */
public final class Seed {

    private Seed() {
    }

    public static Database catalog() {
        Database db = new Database();
        db.insert("products", row("P-1", "Teclado mecânico", "PHYSICAL", 399.00, 140.00, 10, 12, 900, null));
        db.insert("products", row("P-2", "Mouse sem fio", "PHYSICAL", 129.90, 95.00, 30, 0, 120, null));
        db.insert("products", row("P-3", "E-book Java moderno", "DIGITAL", 59.90, 5.00, 0, null, null, "https://loja/dl/ebook-java"));
        db.insert("products", row("P-4", "Curso em vídeo", "DIGITAL", 249.00, 30.00, 20, null, null, "https://loja/dl/curso"));
        db.resetStats();
        return db;
    }

    /** A migração v1 → v2: price (double, reais) vira price_cents (long) + currency. O custo continua em reais. */
    public static void migrate(Database db) {
        db.alter("products", "ADD price_cents BIGINT, ADD currency CHAR(3), DROP price", r -> {
            Object price = r.remove("price");
            r.put("price_cents", Math.round(((Number) price).doubleValue() * 100));
            r.put("currency", "BRL");
        });
    }

    /** Alguém do marketing inseriu direto no banco um tipo que o código não conhece. */
    public static void insertGiftCard(Database db) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", "P-5");
        r.put("name", "Vale-presente R$ 100");
        r.put("kind", "GIFT_CARD");
        r.put("cost", 0.0);
        r.put("promo_pct", 0);
        r.put("stock", null);
        r.put("weight_g", null);
        r.put("download_url", null);
        r.put(db.columns("products").contains("price_cents") ? "price_cents" : "price",
                db.columns("products").contains("price_cents") ? (Object) 10_000L : (Object) 100.0);
        if (db.columns("products").contains("currency")) {
            r.put("currency", "BRL");
        }
        db.insert("products", r);
    }

    private static Map<String, Object> row(String id, String name, String kind, double price, double cost, int promo,
                                           Integer stock, Integer weight, String url) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", id);
        r.put("name", name);
        r.put("kind", kind);
        r.put("price", price);
        r.put("cost", cost);
        r.put("promo_pct", promo);
        r.put("stock", stock);
        r.put("weight_g", weight);
        r.put("download_url", url);
        return r;
    }
}
