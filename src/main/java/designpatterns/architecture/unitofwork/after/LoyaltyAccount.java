package designpatterns.architecture.unitofwork.after;

import java.util.Map;

/** O saldo de pontos de fidelidade de um cliente. */
public final class LoyaltyAccount implements Entity {

    private final String customer;
    private int points;

    public LoyaltyAccount(String customer, int points) {
        this.customer = customer;
        this.points = points;
    }

    public void credit(int n) {
        points += n;
    }

    public int points() {
        return points;
    }

    @Override
    public String table() {
        return "loyalty";
    }

    @Override
    public String id() {
        return customer;
    }

    @Override
    public Map<String, Object> state() {
        return Map.of("points", points);
    }
}
