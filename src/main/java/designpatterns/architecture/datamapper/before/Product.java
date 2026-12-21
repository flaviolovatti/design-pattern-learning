package designpatterns.architecture.datamapper.before;

import designpatterns.architecture.datamapper.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Active Record: o objeto é a linha da tabela products. A regra de preço, o SQL e o nome de cada coluna
 * moram na mesma classe, e os campos são os da tabela, inclusive os que não se aplicam ao tipo de produto.
 */
public final class Product {

    private final Database db;
    private final String id;
    private final String name;
    private final String kind;
    private double price;
    private double cost;
    private int promoPct;
    private int stock;
    private int weightG;
    private String downloadUrl;

    private Product(Database db, Map<String, Object> row) {
        this.db = db;
        this.id = (String) row.get("id");
        this.name = (String) row.get("name");
        this.kind = (String) row.get("kind");
        this.price = ((Number) row.getOrDefault("price", 0)).doubleValue();   // produto novo pode vir sem preço
        this.cost = ((Number) row.get("cost")).doubleValue();
        this.promoPct = (Integer) row.get("promo_pct");
        this.stock = row.get("stock") == null ? 0 : (Integer) row.get("stock");   // nulo vira 0
        this.weightG = row.get("weight_g") == null ? 0 : (Integer) row.get("weight_g");
        this.downloadUrl = (String) row.get("download_url");
    }

    public static Product find(Database db, String id) {
        List<Map<String, Object>> rows = db.select("products", "id = '" + id + "'", r -> r.get("id").equals(id));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("produto não encontrado: " + id);
        }
        return new Product(db, rows.get(0));
    }

    public static List<Product> all(Database db) {
        return db.select("products", "", r -> true).stream().map(r -> new Product(db, r)).toList();
    }

    /** Para criar um produto, nem que seja num teste, é preciso um banco. */
    public static Product create(Database db, String id, String name, String kind, double price, double cost, int promoPct,
                                 Integer stock, Integer weightG, String downloadUrl) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("name", name);
        row.put("kind", kind);
        row.put("price", price);
        row.put("cost", cost);
        row.put("promo_pct", promoPct);
        row.put("stock", stock);
        row.put("weight_g", weightG);
        row.put("download_url", downloadUrl);
        db.insert("products", row);
        return find(db, id);
    }

    public void save() {
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("price", price);
        changes.put("cost", cost);
        changes.put("promo_pct", promoPct);
        db.update("products", "id = '" + id + "'", r -> r.get("id").equals(id), changes);
    }

    /** Preço com a promoção, nunca abaixo de 10% sobre o custo. */
    public long salePriceCents() {
        double promo = price * (100 - promoPct) / 100.0;
        double floor = cost * 1.10;
        return Math.round(Math.max(promo, floor) * 100);
    }

    public boolean isAvailable() {
        return stock > 0;   // o e-book tem stock nulo na tabela, que virou 0
    }

    public void setPromoPct(int promoPct) {
        this.promoPct = promoPct;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String kind() { return kind; }
    public int weightG() { return weightG; }
    public String downloadUrl() { return downloadUrl; }
}
