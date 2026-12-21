package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Money;
import designpatterns.architecture.acl.after.Domain.Order;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Copia os pedidos do ERP para a base nova. A v1 foi escrita às pressas: só copia dezembro
 * e lê o preço com double, truncando. A v2 passa pelo mesmo tradutor do ACL.
 */
public final class Migration {

    private Migration() {
    }

    public static final LocalDate V1_FROM = LocalDate.of(2026, 12, 1);

    public static int v1(LegacyErp erp, NewBackend to) {
        int copied = 0;
        for (Map<String, String> r : erp.todos()) {
            Order o = new ErpTranslator().toDomain(r);
            if (o.issuedOn().isBefore(V1_FROM)) {
                continue;                                   // "novembro a gente copia depois"
            }
            List<Line> lines = new ArrayList<>();
            for (String item : r.get("ITENS").split("\\|")) {
                String[] f = item.split(":");
                double reais = Double.parseDouble(f[2].replace(".", "").replace(",", "."));
                lines.add(new Line(ErpTranslator.sku(f[0]), Integer.parseInt(f[1]), new Money((long) (reais * 100))));
            }
            Customer c = o.customer();
            to.load(new Order(o.id(), c, lines, o.status(), o.issuedOn()));
            copied++;
        }
        return copied;
    }

    public static int v2(LegacyErp erp, NewBackend to) {
        ErpTranslator t = new ErpTranslator();
        int copied = 0;
        for (Map<String, String> r : erp.todos()) {
            to.load(t.toDomain(r));
            copied++;
        }
        return copied;
    }
}
