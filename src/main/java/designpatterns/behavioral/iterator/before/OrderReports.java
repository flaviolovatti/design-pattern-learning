package designpatterns.behavioral.iterator.before;

import designpatterns.behavioral.iterator.Order;
import designpatterns.behavioral.iterator.OrdersApi;
import designpatterns.behavioral.iterator.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * ANTES: cada relatório sabe paginar a API, e cada um escreveu o próprio laço.
 *
 * <p>O detalhe de como a coleção é guardada (páginas, offset, tamanho da página) vazou para todo
 * código que precisa percorrê-la. Três laços, três jeitos de errar:
 * <ul>
 *   <li>{@link #exportCsv}: o laço certo, com do/while.</li>
 *   <li>{@link #totalRevenue}: copiado e "simplificado" para while; testa o tamanho da página antes de somá-la
 *       e perde a última página, que não está cheia.</li>
 *   <li>{@link #firstPendingOf}: para não errar o laço de novo, usa {@link #listAll} e busca na lista.
 *       Correto, mas baixa os 230 pedidos para achar um que está na segunda página.</li>
 * </ul>
 */
public class OrderReports {

    public static final int PAGE_SIZE = 50;

    private final OrdersApi api;

    public OrderReports(OrdersApi api) {
        this.api = api;
    }

    /** Uma linha por pedido. O laço certo. */
    public List<String> exportCsv() {
        List<String> rows = new ArrayList<>();
        int offset = 0;
        Page page;
        do {
            page = api.page(offset, PAGE_SIZE);
            for (Order o : page.items()) rows.add(o.id() + ";" + o.customer() + ";" + o.status() + ";" + o.totalCents());
            offset += PAGE_SIZE;
        } while (page.items().size() == PAGE_SIZE);
        return rows;
    }

    /** Faturamento dos pedidos pagos. O laço copiado com a condição no lugar errado. */
    public long totalRevenue() {
        long sum = 0;
        int offset = 0;
        Page page = api.page(offset, PAGE_SIZE);
        while (page.items().size() == PAGE_SIZE) {
            for (Order o : page.items()) if (o.status().equals("PAGO")) sum += o.totalCents();
            offset += PAGE_SIZE;
            page = api.page(offset, PAGE_SIZE);
        }
        return sum;   // a última página (30 pedidos) foi buscada e nunca somada
    }

    /** O pedido pendente mais recente de um cliente. Correto, mas carrega tudo antes de procurar. */
    public Optional<Order> firstPendingOf(String customer) {
        return listAll().stream().filter(o -> o.status().equals("PENDENTE") && o.customer().equals(customer)).findFirst();
    }

    /** "Para ninguém mais errar o laço": devolve todos os pedidos numa lista. */
    public List<Order> listAll() {
        List<Order> all = new ArrayList<>();
        int offset = 0;
        Page page;
        do {
            page = api.page(offset, PAGE_SIZE);
            all.addAll(page.items());
            offset += PAGE_SIZE;
        } while (page.items().size() == PAGE_SIZE);
        return all;
    }
}
