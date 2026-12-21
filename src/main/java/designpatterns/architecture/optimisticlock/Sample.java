package designpatterns.architecture.optimisticlock;

/** O produto que as duas pessoas do back-office editam em todos os cenários. */
public final class Sample {

    public static final String SKU = "CAF-06";

    private Sample() {
    }

    public static Database database() {
        Database db = new Database();
        db.seed(new Row(SKU, "Cafeteira italiana 6 xícaras", "Alumínio, para fogão a gás", 18_990, 40, 7));
        return db;
    }
}
