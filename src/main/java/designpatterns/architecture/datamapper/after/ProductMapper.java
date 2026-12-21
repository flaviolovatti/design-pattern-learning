package designpatterns.architecture.datamapper.after;

import designpatterns.architecture.datamapper.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O Data Mapper: o único lugar que conhece a tabela products, as colunas e as manias do esquema
 * (custo em reais double, físico e digital na mesma tabela com colunas nulas). Converte linha ↔ objeto
 * nos dois sentidos, e nem o produto sabe que ele existe. Esta versão lê o esquema v2 (price_cents + currency).
 */
public class ProductMapper {

    protected final Database db;

    public ProductMapper(Database db) {
        this.db = db;
    }

    public Optional<Product> find(String id) {
        return db.select("products", "id = '" + id + "'", r -> r.get("id").equals(id)).stream().map(this::toProduct).findFirst();
    }

    public List<Product> findAll() {
        return db.select("products", "", r -> true).stream().map(this::toProduct).toList();
    }

    public void insert(Product p) {
        db.insert("products", toRow(p));
    }

    public void update(Product p) {
        Map<String, Object> row = toRow(p);
        row.remove("id");
        db.update("products", "id = '" + p.id() + "'", r -> r.get("id").equals(p.id()), row);
    }

    // ---------- linha → objeto ----------

    protected Product toProduct(Map<String, Object> row) {
        String id = (String) row.get("id");
        String name = (String) row.get("name");
        long price = readPrice(row);
        long cost = Math.round(((Number) row.get("cost")).doubleValue() * 100);
        int promo = (Integer) row.get("promo_pct");
        String kind = (String) row.get("kind");
        return switch (kind) {
            case "PHYSICAL" -> new PhysicalProduct(id, name, price, cost, promo, (Integer) row.get("stock"), (Integer) row.get("weight_g"));
            case "DIGITAL" -> new DigitalProduct(id, name, price, cost, promo, (String) row.get("download_url"));
            default -> throw new IllegalStateException("kind desconhecido em " + id + ": " + kind);
        };
    }

    // ---------- objeto → linha ----------

    protected Map<String, Object> toRow(Product p) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", p.id());
        row.put("name", p.name());
        writePrice(p, row);
        row.put("cost", p.costCents() / 100.0);
        row.put("promo_pct", p.promoPct());
        if (p instanceof PhysicalProduct ph) {
            row.put("kind", "PHYSICAL");
            row.put("stock", ph.stock());
            row.put("weight_g", ph.weightGrams());
            row.put("download_url", null);
        } else if (p instanceof DigitalProduct d) {
            row.put("kind", "DIGITAL");
            row.put("stock", null);
            row.put("weight_g", null);
            row.put("download_url", d.downloadUrl());
        } else {
            throw new IllegalStateException("sem mapeamento para " + p.getClass().getSimpleName());
        }
        return row;
    }

    // ---------- o que a migração v1 → v2 mudou: só estes dois métodos ----------

    protected long readPrice(Map<String, Object> row) {
        return (Long) row.get("price_cents");
    }

    protected void writePrice(Product p, Map<String, Object> row) {
        row.put("price_cents", p.priceCents());
        row.put("currency", "BRL");
    }
}
