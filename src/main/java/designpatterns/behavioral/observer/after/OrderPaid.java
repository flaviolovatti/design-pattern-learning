package designpatterns.behavioral.observer.after;

/** O evento: um fato que já aconteceu, imutável, no passado. */
public record OrderPaid(String orderId, String customer, long cents) {
}
