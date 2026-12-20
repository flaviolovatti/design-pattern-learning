package designpatterns.behavioral.iterator;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.iterator.after.Orders;
import designpatterns.behavioral.iterator.modern.OrderStreams;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Demo do Iterator com uma API de pedidos paginada em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/20-iterator.html.
 */
public class IteratorDemo {

    static final int N = 230;
    static final int PAGE = 50;
    static final String CUSTOMER = "cliente 3";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_changingCollection();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada relatório escreve o próprio laço de paginação");
        OrdersApi api = OrdersApi.withOrders(N);
        var reports = new designpatterns.behavioral.iterator.before.OrderReports(api);
        say("%d pedidos na API, páginas de %d: 4 cheias e uma de %d.", N, PAGE, N % PAGE);

        api.resetRequests();
        List<String> csv = reports.exportCsv();
        say("exportCsv:          %3d linhas            %d requisições  (do/while: certo)", csv.size(), api.requests());

        api.resetRequests();
        long revenue = reports.totalRevenue();
        int revenueRequests = api.requests();
        long real = new designpatterns.behavioral.iterator.after.OrderReports(new Orders(OrdersApi.withOrders(N), PAGE)).totalRevenue();
        say("totalRevenue:       %15s      %d requisições", brl(revenue), revenueRequests);
        say("💥 O faturamento real é %s: faltam %s.", brl(real), brl(real - revenue));
        say("   O while testa se a página está cheia antes de somá-la: a última (30 pedidos) é buscada e descartada.");

        api.resetRequests();
        Optional<Order> first = reports.firstPendingOf(CUSTOMER);
        say("firstPendingOf:     %-20s %d requisições", first.map(Order::id).orElse("-"), api.requests());
        say("💥 O pedido está na segunda página, mas listAll() baixou os %d pedidos antes de procurar.", N);
        say("   Com 2 milhões de pedidos, é uma lista de 2 milhões na memória para achar um.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: um iterador sabe paginar, os relatórios só percorrem");
        OrdersApi api = OrdersApi.withOrders(N);
        Orders orders = new Orders(api, PAGE);
        var reports = new designpatterns.behavioral.iterator.after.OrderReports(orders);

        api.resetRequests();
        say("exportCsv:          %3d linhas            %d requisições", reports.exportCsv().size(), api.requests());
        api.resetRequests();
        say("totalRevenue:       %15s      %d requisições", brl(reports.totalRevenue()), api.requests());
        api.resetRequests();
        say("firstPendingOf:     %-20s %d requisições  (o for-each para no return, na página 2)",
                reports.firstPendingOf(CUSTOMER).map(Order::id).orElse("-"), api.requests());
        say("Os três relatórios são for-each. O laço de paginação existe uma vez, em OrderIterator.hasNext().");

        section("Duas travessias ao mesmo tempo, cada uma com a sua posição");
        Iterator<Order> a = orders.iterator();
        Iterator<Order> b = orders.iterator();
        for (int i = 0; i < 3; i++) a.next();
        say("a avançou 3: próximo de a = %s", a.next().id());
        say("b não andou: próximo de b = %s", b.next().id());
        say("A posição mora no iterador, não na coleção: Orders não tem \"página atual\".");
    }

    static void scenario3_changingCollection() {
        title("Cenário 3 — A coleção muda durante a travessia");
        section("Em memória: remover cancelados de uma lista");
        List<Order> firstPage = new ArrayList<>(OrdersApi.withOrders(N).pageBefore(null, PAGE).items());
        try {
            for (Order o : firstPage) if (o.status().equals("CANCELADO")) firstPage.remove(o);
        } catch (ConcurrentModificationException e) {
            say("✗ for-each + list.remove(): ConcurrentModificationException");
            say("  O iterador do ArrayList é fail-fast: percebe que a lista mudou por fora e para, em vez de pular itens.");
        }
        firstPage = new ArrayList<>(OrdersApi.withOrders(N).pageBefore(null, PAGE).items());
        for (Iterator<Order> it = firstPage.iterator(); it.hasNext(); ) if (it.next().status().equals("CANCELADO")) it.remove();
        say("✓ iterator.remove(): %d pedidos restantes. Ou, sem laço: list.removeIf(o -> o.status().equals(\"CANCELADO\")).", firstPage.size());

        section("Na API: chegam 3 pedidos novos enquanto a exportação roda");
        OrdersApi offsetApi = OrdersApi.withOrders(N);
        offsetApi.afterRequest(1, () -> offsetApi.arrive(3));
        List<String> byOffset = new designpatterns.behavioral.iterator.before.OrderReports(offsetApi).exportCsv();
        say("por offset (antes):  %d linhas, %d ids distintos, %d duplicados", byOffset.size(), distinct(byOffset), byOffset.size() - distinct(byOffset));
        say("💥 Os 3 pedidos novos entraram no topo e empurraram tudo: o offset 50 agora aponta para");
        say("   P-1183, que já tinha vindo na primeira página (e P-1182 e P-1181 também).");
        say("   Se um pedido sumisse no meio, o efeito seria o contrário: um pedido pulado.");

        OrdersApi cursorApi = OrdersApi.withOrders(N);
        cursorApi.afterRequest(1, () -> cursorApi.arrive(3));
        List<String> byCursor = new designpatterns.behavioral.iterator.after.OrderReports(new Orders(cursorApi, PAGE)).exportCsv();
        say("por cursor (depois): %d linhas, %d ids distintos, %d duplicados", byCursor.size(), distinct(byCursor), byCursor.size() - distinct(byCursor));
        say("A posição do iterador é \"depois de P-1181\", não \"depois do 50º\": pedidos novos não a deslocam.");
        say("Como o iterador esconde a paginação, trocar offset por cursor mudou um arquivo, e nenhum relatório.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: a paginação como Stream preguiçoso");
        OrdersApi api = OrdersApi.withOrders(N);

        api.resetRequests();
        long revenue = OrderStreams.orders(api, PAGE).filter(o -> o.status().equals("PAGO")).mapToLong(Order::totalCents).sum();
        say("faturamento:            %15s   %d requisições", brl(revenue), api.requests());

        api.resetRequests();
        Optional<Order> first = OrderStreams.orders(api, PAGE).filter(o -> o.status().equals("PENDENTE") && o.customer().equals(CUSTOMER)).findFirst();
        say("pendente do cliente 3:  %-18s %d requisições", first.map(Order::id).orElse("-"), api.requests());

        api.resetRequests();
        List<String> latest = OrderStreams.orders(api, PAGE).limit(10).map(Order::id).toList();
        say("10 mais recentes:       %s … %s   %d requisição", latest.get(0), latest.get(9), api.requests());

        api.resetRequests();
        List<Integer> batches = OrderStreams.pages(api, PAGE).map(p -> p.items().size()).toList();
        say("em lotes de página:     %s   %d requisições", batches, api.requests());
        say("Stream.iterate(primeira, temMais, próxima) + flatMap: o iterador é do JDK, a paginação continua");
        say("escondida, e findFirst/limit param de buscar páginas assim que têm o que precisam.");
        say("Cuidado: o Stream é de uso único. Para percorrer duas vezes, chame orders(api, 50) de novo.");
    }

    private static int distinct(List<String> rows) {
        Set<String> ids = new HashSet<>();
        for (String r : rows) ids.add(r.substring(0, r.indexOf(';')));
        return ids.size();
    }
}
