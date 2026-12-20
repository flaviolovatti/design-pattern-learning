package designpatterns.architecture.repository.before;

import designpatterns.architecture.repository.Database;

/** Faturamento: soma os pedidos que não foram cancelados. */
public final class ReportService {

    private final Database db;

    public ReportService(Database db) {
        this.db = db;
    }

    public long revenueCents() {
        return db.select("orders", "status <> 'CANCELADO'", r -> !"CANCELADO".equals(r.get("status")))
                .stream().mapToLong(r -> (Long) r.get("total_cents")).sum();
    }
}
