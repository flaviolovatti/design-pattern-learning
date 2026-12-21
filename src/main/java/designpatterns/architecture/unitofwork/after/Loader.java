package designpatterns.architecture.unitofwork.after;

import designpatterns.architecture.unitofwork.Database;

import java.util.Map;

/**
 * Carrega objetos do banco e os registra como limpos na unidade de trabalho (com snapshot).
 * Se o objeto já foi carregado nesta unidade, devolve o mesmo: um mapa de identidade.
 */
public final class Loader {

    private final Database db;
    private final UnitOfWork uow;

    public Loader(Database db, UnitOfWork uow) {
        this.db = db;
        this.uow = uow;
    }

    public StockItem stock(String sku) {
        return uow.loaded("stock", sku, StockItem.class).orElseGet(() -> {
            Map<String, Object> r = db.find("stock", sku).orElseThrow();
            StockItem s = new StockItem(sku, (Integer) r.get("qty"));
            uow.registerClean(s);
            return s;
        });
    }

    public LoyaltyAccount loyalty(String customer) {
        return uow.loaded("loyalty", customer, LoyaltyAccount.class).orElseGet(() -> {
            Map<String, Object> r = db.find("loyalty", customer).orElseThrow();
            LoyaltyAccount a = new LoyaltyAccount(customer, (Integer) r.get("points"));
            uow.registerClean(a);
            return a;
        });
    }

    public Cart cart(String customer) {
        return uow.loaded("carts", customer, Cart.class).orElseGet(() -> {
            Map<String, Object> r = db.find("carts", customer).orElseThrow();
            Cart c = new Cart(customer, (Integer) r.get("items"));
            uow.registerClean(c);
            return c;
        });
    }
}
