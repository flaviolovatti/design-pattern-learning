package designpatterns.behavioral.iterator.after;

import designpatterns.behavioral.iterator.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Os mesmos três relatórios, sem nenhum laço de paginação. Nenhum deles sabe que existe página,
 * offset ou cursor.
 */
public final class OrderReports {

    private final Iterable<Order> orders;

    public OrderReports(Iterable<Order> orders) {
        this.orders = orders;
    }

    public List<String> exportCsv() {
        List<String> rows = new ArrayList<>();
        for (Order o : orders) rows.add(o.id() + ";" + o.customer() + ";" + o.status() + ";" + o.totalCents());
        return rows;
    }

    public long totalRevenue() {
        long sum = 0;
        for (Order o : orders) if (o.status().equals("PAGO")) sum += o.totalCents();
        return sum;
    }

    /** Para no primeiro que encontra: as páginas seguintes nunca são buscadas. */
    public Optional<Order> firstPendingOf(String customer) {
        for (Order o : orders) {
            if (o.status().equals("PENDENTE") && o.customer().equals(customer)) return Optional.of(o);
        }
        return Optional.empty();
    }
}
