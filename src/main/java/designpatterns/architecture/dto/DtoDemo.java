package designpatterns.architecture.dto;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.dto.before.OrderController;
import designpatterns.architecture.dto.modern.OrderViews;
import designpatterns.architecture.dto.modern.OrderViews.ApiVersion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo do DTO com a API de pedidos que o app da loja consome, em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/31-dto.html.
 */
public class DtoDemo {

    static final String DETAIL = "P-1006";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_refactor();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: a API devolve e recebe a entidade");
        section("GET /orders/" + DETAIL + ", serializando Order direto");
        Database db = Sample.database();
        try {
            new OrderController(db, false).detail(DETAIL);
        } catch (Json.CycleException e) {
            say("💥 %s", e.getMessage());
            say("%d consultas antes de cair: o pedido e, pelo ciclo, a lista de pedidos da cliente.", db.queries());
        }

        section("O remendo: ignorar Customer.orders (o @JsonIgnore)");
        db = Sample.database();
        String json = new OrderController(db, true).detail(DETAIL);
        say("%d bytes em %d consultas:", Json.bytes(json), db.queries());
        db.log().forEach(l -> say("  %s", l));
        List<String> leaks = Leaks.paths(Json.parse(json));
        say("💥 %d campos internos no JSON que vai para o celular:", leaks.size());
        leaks.forEach(l -> say("  %s", l));
        say("E a tela ainda precisa do rastreio: GET /orders/%s/tracking, mais uma chamada.", DETAIL);
        db.resetStats();
        String tr = new OrderController(db, true).tracking(DETAIL);
        say("rastreio: %d bytes, %d consulta, e mais um campo interno: %s", Json.bytes(tr), db.queries(),
                Leaks.paths(Json.parse(tr)));
        int detailCalls = 2;
        int detailBytes = Json.bytes(json) + Json.bytes(tr);
        say("tela do pedido: %d chamadas, %d bytes", detailCalls, detailBytes);

        section("Tela \"meus pedidos\": GET /orders?customer=C-7");
        db = Sample.database();
        OrderController api = new OrderController(db, true);
        String list = api.list(Sample.CUSTOMER);
        int listQueries = db.queries();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) Json.parse(list);
        int calls = 1;
        int bytes = Json.bytes(list);
        for (Map<String, Object> r : rows) {
            if ("ENVIADO".equals(r.get("status"))) {   // o app pede o rastreio de cada enviado
                bytes += Json.bytes(api.tracking((String) r.get("id")));
                calls++;
            }
        }
        say("%d pedidos: %d bytes na lista, %d consultas para montá-la", rows.size(), Json.bytes(list), listQueries);
        say("💥 1 consulta dos pedidos + %d de itens + %d de produtos: o serializador abriu cada Lazy (N+1 duas vezes).",
                count(db, "order_items"), count(db, "products"));
        say("💥 %d chamadas HTTP (a lista + 1 rastreio por pedido enviado), %d bytes, %d consultas no total",
                calls, bytes, db.queries());
        say("💥 %d ocorrências de campos internos na lista", Leaks.paths(Json.parse(list)).size());

        section("POST /orders com duas chaves a mais no corpo");
        db = Sample.database();
        Order o = new OrderController(db, true).place(malicious());
        say("corpo: %s", Json.write(malicious()));
        say("💥 pedido %s criado como %s, desconto %s, total %s", o.id(), o.status(), brl(o.discountCents()), brl(o.totalCents()));
        say("O binder copiou status e discountCents para a entidade, porque são nomes de campo de Order.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: DTOs desenhados pela tela e um assembler");
        section("GET /orders/" + DETAIL + " → OrderDetailDto");
        Database db = Sample.database();
        var api = new designpatterns.architecture.dto.after.OrderController(db);
        String json = api.detail(DETAIL);
        say("%d bytes, %d consultas, 1 chamada, %d campos internos:", Json.bytes(json), db.queries(),
                Leaks.paths(Json.parse(json)).size());
        db.log().forEach(l -> say("  %s", l));
        say("%s", json);

        section("GET /orders?customer=C-7 → List<OrderSummaryDto>");
        db = Sample.database();
        api = new designpatterns.architecture.dto.after.OrderController(db);
        String list = api.list(Sample.CUSTOMER);
        say("20 pedidos: %d bytes, %d consultas, 1 chamada, %d campos internos", Json.bytes(list), db.queries(),
                Leaks.paths(Json.parse(list)).size());
        db.log().forEach(l -> say("  %s", l));
        @SuppressWarnings("unchecked")
        Map<String, Object> first = ((List<Map<String, Object>>) Json.parse(list)).get(5);
        say("o app: %s", MobileApp.listLine(first, (String) first.get("trackingStatus")));

        section("POST /orders: o mesmo corpo com status e discountCents");
        db = Sample.database();
        api = new designpatterns.architecture.dto.after.OrderController(db);
        try {
            api.place(malicious());
        } catch (Json.UnknownFieldException e) {
            say("400 Bad Request: %s", e.getMessage());
        }
        Order o = api.place(honest());
        say("sem as chaves a mais → 201 %s, %s, desconto %s, total %s", o.id(), o.status(), brl(o.discountCents()), brl(o.totalCents()));
        say("PlaceOrderRequest só tem customerId, skus e address. Status e desconto são decisões do servidor.");
    }

    static void scenario3_refactor() {
        title("Cenário 3 — O refactor da entidade: placedAt → createdAt, status → state");
        section("Antes: o contrato da API é a entidade");
        Database db = Sample.database();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) Json.parse(new OrderController(db, true).listAfterRefactor(Sample.CUSTOMER));
        rows.stream().skip(4).limit(2).forEach(r -> say("o app: %s", MobileApp.listLine(r, null)));
        long broken = rows.stream().filter(MobileApp::broken).count();
        say("💥 %d de %d linhas sem data e sem status: o app procura placedAt e status, e o JSON agora diz createdAt e state.",
                broken, rows.size());
        say("Ninguém mexeu na API. Mexeram numa classe Java, e o app que está nas lojas quebrou.");

        section("Depois: o contrato é o DTO");
        db = Sample.database();
        var api = new designpatterns.architecture.dto.after.OrderController(db);
        String before = api.list(Sample.CUSTOMER);
        String after = api.listAfterRefactor(Sample.CUSTOMER);
        say("JSON antes do refactor == JSON depois: %s (%d bytes nos dois)", before.equals(after), Json.bytes(after));
        say("Só OrderAssembler.summary mudou: o.createdAt() e o.state() no lugar de o.placedAt() e o.status().");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: records, versões seladas e entrada que valida a si mesma");
        section("A mesma lista em duas versões");
        Database db = Sample.database();
        var api = new OrderViews.Api(db);
        String v1 = api.list(Sample.CUSTOMER, ApiVersion.V1);
        String v2 = api.list(Sample.CUSTOMER, ApiVersion.V2);
        String classic = new designpatterns.architecture.dto.after.OrderController(Sample.database()).list(Sample.CUSTOMER);
        say("v1: %d bytes; idêntica ao JSON do OrderSummaryDto: %s", Json.bytes(v1), v1.equals(classic));
        say("v2: %d bytes (Money e TrackingView no lugar de números e textos soltos)", Json.bytes(v2));
        Database one = Sample.database();
        Order o = one.orderById(DETAIL);
        Tracking t = one.trackingOf(DETAIL).orElseThrow();
        for (ApiVersion v : ApiVersion.values()) {
            OrderViews.OrderSummary s = OrderViews.summary(o, t, v);
            say("%s", Json.write(s));
            say("  o app: %s", OrderViews.appLine(s));
        }

        section("POST /orders com o record PlaceOrder");
        api = new OrderViews.Api(Sample.database());
        try {
            api.place(malicious());
        } catch (Json.UnknownFieldException e) {
            say("com status e discountCents → 400: %s", e.getMessage());
        }
        Map<String, Object> empty = new LinkedHashMap<>(honest());
        empty.put("skus", List.of());
        try {
            api.place(empty);
        } catch (IllegalArgumentException e) {
            say("com skus vazio             → 400: %s", e.getMessage());
        }
        Order created = api.place(honest());
        say("corpo certo                → 201 %s, %s, total %s", created.id(), created.status(), brl(created.totalCents()));

        section("Records têm equals: o teste do assembler é um assertEquals");
        OrderViews.OrderDetail got = new OrderViews.Api(Sample.database()).detailView(DETAIL);
        OrderViews.OrderDetail expected = new OrderViews.OrderDetail(DETAIL, "2026-11-06", "ENVIADO", "Marina Souza",
                "Rua das Flores, 16", List.of(new OrderViews.Line("Headset gamer", 2, 27_490), new OrderViews.Line("Cabo USB-C", 1, 4_990)),
                0, 59_970, new OrderViews.TrackingView("RápidoLog", "RL908226", "em trânsito", "saiu do centro de distribuição de Cajamar"));
        say("detailView(\"%s\").equals(esperado): %s", DETAIL, got.equals(expected));
        say("toString: %s", got.toString().substring(0, 96) + "…");
        say("Com a classe JavaBean, esse teste precisaria comparar campo a campo ou escrever equals à mão.");
    }

    private static Map<String, Object> honest() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerId", Sample.CUSTOMER);
        body.put("skus", List.of("SKU-103", "SKU-111"));
        body.put("address", "Rua das Flores, 16");
        return body;
    }

    private static Map<String, Object> malicious() {
        Map<String, Object> body = honest();
        body.put("status", "PAGO");
        body.put("discountCents", 39_980L);
        return body;
    }

    private static long count(Database db, String table) {
        return db.log().stream().filter(l -> l.startsWith("SELECT * FROM " + table + " ")).count();
    }
}
