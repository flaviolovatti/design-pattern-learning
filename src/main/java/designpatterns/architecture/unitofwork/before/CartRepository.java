package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;

/** Apaga o carrinho depois que ele virou pedido. */
public final class CartRepository {

    private final Database db;

    public CartRepository(Database db) {
        this.db = db;
    }

    public void delete(String customer) {
        db.delete("carts", customer);
    }
}
