package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;

import java.util.Map;

/** Credita pontos de fidelidade: lê o saldo e grava o novo, na hora. */
public final class LoyaltyRepository {

    private final Database db;

    public LoyaltyRepository(Database db) {
        this.db = db;
    }

    public void credit(String customer, int points) {
        int current = (Integer) db.find("loyalty", customer).orElseThrow().get("points");
        db.update("loyalty", customer, Map.of("points", current + points));
    }
}
