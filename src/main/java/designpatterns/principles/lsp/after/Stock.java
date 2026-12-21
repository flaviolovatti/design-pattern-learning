package designpatterns.principles.lsp.after;

/** O contador de estoque que os itens Reservable usam, para que todos cumpram o contrato do mesmo jeito. */
final class Stock {

    private int available;

    Stock(int available) {
        this.available = available;
    }

    int available() {
        return available;
    }

    boolean take(int qty) {
        if (qty < 1) {
            throw new IllegalArgumentException("quantidade inválida: " + qty);
        }
        if (qty > available) {
            return false;
        }
        available -= qty;
        return true;
    }
}
