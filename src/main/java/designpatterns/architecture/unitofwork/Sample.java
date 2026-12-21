package designpatterns.architecture.unitofwork;

import java.util.List;
import java.util.Map;

/**
 * O cenário: a cliente-7 fecha o pedido P-2001 com três itens (R$ 1.728,70).
 * Fechar grava o pedido e os itens, baixa o estoque, credita 1 ponto por real e apaga o carrinho.
 */
public final class Sample {

    private Sample() {
    }

    public static final String CUSTOMER = "cliente-7";
    public static final String ORDER = "P-2001";
    public static final int POINTS = 120;

    public record Line(String sku, String name, int qty, long priceCents) {
        public long subtotal() {
            return qty * priceCents;
        }
    }

    public static final List<Line> LINES = List.of(
            new Line("SKU-1", "teclado", 1, 24_990),
            new Line("SKU-2", "mouse", 2, 8_990),
            new Line("SKU-3", "monitor", 1, 129_900));

    public static final Map<String, Integer> STOCK = Map.of("SKU-1", 10, "SKU-2", 20, "SKU-3", 5);

    public static long total(List<Line> lines) {
        return lines.stream().mapToLong(Line::subtotal).sum();
    }

    public static Database database() {
        Database db = new Database();
        for (String sku : List.of("SKU-1", "SKU-2", "SKU-3")) {
            db.insert("stock", sku, Map.of("qty", STOCK.get(sku)));
        }
        db.insert("loyalty", CUSTOMER, Map.of("points", POINTS));
        db.insert("carts", CUSTOMER, Map.of("items", 3));
        db.resetStats();
        return db;
    }

    /** Uma linha com o estado das cinco tabelas. */
    public static String state(Database db) {
        String order = db.peek("orders", ORDER).map(r -> r.get("status") + ", " + db.count("order_items") + " itens").orElse("não existe");
        return "pedido: " + order
                + " · estoque: " + qty(db, "SKU-1") + "/" + qty(db, "SKU-2") + "/" + qty(db, "SKU-3")
                + " · pontos: " + db.peek("loyalty", CUSTOMER).orElseThrow().get("points")
                + " · carrinho: " + (db.count("carts") == 1 ? "existe" : "apagado");
    }

    /** O fechamento é tudo ou nada: as quatro partes têm que ter acontecido juntas, ou nenhuma. */
    public static String consistency(Database db) {
        boolean order = db.count("orders") == 1;
        boolean stock = qty(db, "SKU-1") != STOCK.get("SKU-1");
        boolean points = !db.peek("loyalty", CUSTOMER).orElseThrow().get("points").equals(POINTS);
        boolean cart = db.count("carts") == 0;
        if (order == stock && stock == points && points == cart) {
            return order ? "consistente: tudo aconteceu" : "consistente: nada aconteceu";
        }
        return "💥 inconsistente: pedido " + mark(order) + ", estoque " + mark(stock) + ", pontos " + mark(points) + ", carrinho apagado " + mark(cart);
    }

    private static int qty(Database db, String sku) {
        return (Integer) db.peek("stock", sku).orElseThrow().get("qty");
    }

    private static String mark(boolean b) {
        return b ? "✓" : "✗";
    }
}
