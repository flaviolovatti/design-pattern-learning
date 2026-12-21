package designpatterns.architecture.aggregate.modern;

/** Outro agregado, outro record: o estoque de um produto. Reage a OrderPaid em outra transação. */
public record Stock(String sku, int available) {

    public sealed interface Reservation permits Reserved, Insufficient { }
    public record Reserved(Stock next) implements Reservation { }
    public record Insufficient(int missing) implements Reservation { }

    public Reservation reserve(int qty) {
        return qty <= available ? new Reserved(new Stock(sku, available - qty)) : new Insufficient(qty - available);
    }
}
