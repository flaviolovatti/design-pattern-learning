package designpatterns.architecture.acl.before;

import designpatterns.architecture.acl.LegacyErp;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Relatório de pedidos ativos, escrito depois: "ativo é tudo que não foi cancelado".
 * Quem escreveu conhecia o "07" e não o "08". O valor ele lê de um terceiro jeito.
 */
public final class ActiveOrdersReport {

    private final LegacyErp erp;

    public ActiveOrdersReport(LegacyErp erp) {
        this.erp = erp;
    }

    public record Totals(int count, long cents) { }

    public Totals active() {
        int count = 0;
        long cents = 0;
        for (Map<String, String> r : erp.todos()) {
            LegacyOrder o = LegacyOrder.from(r);
            if (!o.statusErp.equals("07")) {
                count++;
                cents += new BigDecimal(o.vlrtot.replace(".", "").replace(",", ".")).movePointRight(2).longValueExact();
            }
        }
        return new Totals(count, cents);
    }
}
