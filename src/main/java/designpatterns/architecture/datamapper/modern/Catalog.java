package designpatterns.architecture.datamapper.modern;

import designpatterns.architecture.datamapper.Database;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Moderno: o domínio como records selados (Physical | Digital) e o mapeamento como dados, um par de funções
 * linha → objeto e objeto → linha. A tabela única com coluna kind vira um switch na leitura, e a escrita
 * é um switch sobre o tipo selado: um tipo novo não compila enquanto o mapper não souber gravá-lo.
 */
public final class Catalog {

    private Catalog() {
    }

    public record Money(long cents, String currency) {
        public Money {
            Objects.requireNonNull(currency);
            if (cents < 0) {
                throw new IllegalArgumentException("valor negativo: " + cents);
            }
        }

        public Money percent(int pct) {
            return new Money(cents * pct / 100, currency);
        }

        public Money max(Money other) {
            if (!currency.equals(other.currency)) {
                throw new IllegalArgumentException(currency + " × " + other.currency);
            }
            return cents >= other.cents ? this : other;
        }
    }

    public sealed interface Product permits Physical, Digital {
        String id();
        String name();
        Money price();
        Money cost();
        int promoPct();

        /** Preço com a promoção, nunca abaixo de 10% sobre o custo. */
        default Money salePrice() {
            return price().percent(100 - promoPct()).max(cost().percent(110));
        }
    }

    public record Physical(String id, String name, Money price, Money cost, int promoPct, int stock, int weightGrams)
            implements Product { }

    public record Digital(String id, String name, Money price, Money cost, int promoPct, String downloadUrl)
            implements Product { }

    public static boolean available(Product p) {
        return switch (p) {
            case Physical ph -> ph.stock() > 0;
            case Digital d -> true;
        };
    }

    // ---------- o mapeamento como dados ----------

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(Map<String, Object> row);
    }

    /** Tudo o que a tabela precisa saber de um tipo: nome, chave, leitura e escrita. */
    public record Mapping<T>(String table, Function<T, String> id, RowMapper<T> fromRow, Function<T, Map<String, Object>> toRow) { }

    public static final Mapping<Product> PRODUCTS = new Mapping<>("products", Product::id, Catalog::read, Catalog::write);

    private static Product read(Map<String, Object> r) {
        String id = (String) r.get("id");
        String name = (String) r.get("name");
        Money price = new Money((Long) r.get("price_cents"), (String) r.get("currency"));
        Money cost = new Money(Math.round(((Number) r.get("cost")).doubleValue() * 100), "BRL");
        int promo = (Integer) r.get("promo_pct");
        String kind = (String) r.get("kind");
        return switch (kind) {
            case "PHYSICAL" -> new Physical(id, name, price, cost, promo, (Integer) r.get("stock"), (Integer) r.get("weight_g"));
            case "DIGITAL" -> new Digital(id, name, price, cost, promo, (String) r.get("download_url"));
            default -> throw new IllegalStateException("kind desconhecido em " + id + ": " + kind);
        };
    }

    private static Map<String, Object> write(Product p) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", p.id());
        r.put("name", p.name());
        r.put("price_cents", p.price().cents());
        r.put("currency", p.price().currency());
        r.put("cost", p.cost().cents() / 100.0);
        r.put("promo_pct", p.promoPct());
        switch (p) {   // sem default: o compilador exige um caso por tipo selado
            case Physical ph -> {
                r.put("kind", "PHYSICAL");
                r.put("stock", ph.stock());
                r.put("weight_g", ph.weightGrams());
                r.put("download_url", null);
            }
            case Digital d -> {
                r.put("kind", "DIGITAL");
                r.put("stock", null);
                r.put("weight_g", null);
                r.put("download_url", d.downloadUrl());
            }
        }
        return r;
    }

    /** Um mapper genérico: recebe o Mapping e faz find, findAll, insert e update para qualquer tipo. */
    public static final class Table<T> {
        private final Database db;
        private final Mapping<T> m;

        public Table(Database db, Mapping<T> m) {
            this.db = db;
            this.m = m;
        }

        public Optional<T> find(String id) {
            return db.select(m.table(), "id = '" + id + "'", r -> r.get("id").equals(id)).stream().map(m.fromRow()::map).findFirst();
        }

        public List<T> findAll() {
            return db.select(m.table(), "", r -> true).stream().map(m.fromRow()::map).toList();
        }

        public void insert(T t) {
            db.insert(m.table(), m.toRow().apply(t));
        }

        public void update(T t) {
            Map<String, Object> row = m.toRow().apply(t);
            String id = m.id().apply(t);
            row.remove("id");
            db.update(m.table(), "id = '" + id + "'", r -> r.get("id").equals(id), row);
        }
    }
}
