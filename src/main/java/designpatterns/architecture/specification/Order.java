package designpatterns.architecture.specification;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** O pedido como a política de devolução o enxerga. deliveredAt é null enquanto está em trânsito. */
public record Order(String id, String customer, boolean vip, String product, boolean personalized,
                    Status status, LocalDate purchasedAt, LocalDate deliveredAt, boolean defectReported) {

    public enum Status { EM_TRANSITO, ENTREGUE }

    public long daysSinceDelivery(LocalDate today) {
        return deliveredAt == null ? Long.MAX_VALUE : ChronoUnit.DAYS.between(deliveredAt, today);
    }

    public long daysSincePurchase(LocalDate today) {
        return ChronoUnit.DAYS.between(purchasedAt, today);
    }
}
