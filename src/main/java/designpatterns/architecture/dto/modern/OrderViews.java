package designpatterns.architecture.dto.modern;

import designpatterns.architecture.dto.Database;
import designpatterns.architecture.dto.Json;
import designpatterns.architecture.dto.Lazy;
import designpatterns.architecture.dto.Order;
import designpatterns.architecture.dto.OrderItem;
import designpatterns.architecture.dto.Product;
import designpatterns.architecture.dto.Tracking;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Moderno: DTOs como records (imutáveis, equals e toString de graça), records aninhados para as partes,
 * validação da entrada no construtor compacto e as versões da API como records selados, servidas lado a lado.
 */
public final class OrderViews {

    private OrderViews() {
    }

    public enum ApiVersion { V1, V2 }

    // ---------- saída ----------

    /** O contrato da lista. O app antigo lê V1; o novo lê V2. Os dois existem enquanto houver app antigo na rua. */
    public sealed interface OrderSummary permits SummaryV1, SummaryV2 { }

    public record SummaryV1(String id, String placedAt, String status, long totalCents, int itemCount, String trackingStatus)
            implements OrderSummary { }

    /** A v2 troca centavos soltos por Money e o texto de rastreio por um objeto. */
    public record SummaryV2(String id, String placedAt, String status, Money total, int itemCount, TrackingView tracking)
            implements OrderSummary { }

    public record Money(long cents, String currency) { }

    public record TrackingView(String carrier, String code, String status, String lastEvent) {
        static TrackingView of(Tracking t) {
            return t == null ? null : new TrackingView(t.carrier(), t.code(), t.status(), t.lastEvent());
        }
    }

    public record Line(String name, int qty, long unitPriceCents) { }

    public record OrderDetail(String id, String placedAt, String status, String customerName, String address,
                              List<Line> items, long discountCents, long totalCents, TrackingView tracking) {
        public OrderDetail {
            items = List.copyOf(items);
        }
    }

    /** O assembler virou funções estáticas: uma expressão por versão. */
    public static OrderSummary summary(Order o, Tracking t, ApiVersion v) {
        return switch (v) {
            case V1 -> new SummaryV1(o.id(), o.placedAt(), o.status().name(), o.totalCents(), o.itemCount(),
                    t == null ? null : t.status());
            case V2 -> new SummaryV2(o.id(), o.placedAt(), o.status().name(), new Money(o.totalCents(), "BRL"),
                    o.itemCount(), TrackingView.of(t));
        };
    }

    public static OrderDetail detail(Order o, Map<String, Product> products, Tracking t) {
        return new OrderDetail(o.id(), o.placedAt(), o.status().name(), o.customer().name(), o.address(),
                o.items().stream().map(i -> new Line(products.get(i.sku()).name(), i.qty(), i.unitPriceCents())).toList(),
                o.discountCents(), o.totalCents(), TrackingView.of(t));
    }

    /** O que o app faz com cada versão, com record patterns: o compilador cobra as duas. */
    public static String appLine(OrderSummary s) {
        return switch (s) {
            case SummaryV1(var id, var at, var status, var cents, var n, var tr) ->
                    "v1 " + id + " · " + at + " · " + status + " · " + cents + " centavos" + (tr == null ? "" : " · " + tr);
            case SummaryV2(var id, var at, var status, Money(var cents, var cur), var n, var tr) ->
                    "v2 " + id + " · " + at + " · " + status + " · " + cents + " " + cur + (tr == null ? "" : " · " + tr.status() + " (" + tr.code() + ")");
        };
    }

    // ---------- entrada ----------

    /** O pedido de entrada valida a si mesmo: se o record existe, ele é válido. */
    public record PlaceOrder(String customerId, List<String> skus, String address) {
        public PlaceOrder {
            Objects.requireNonNull(customerId, "customerId é obrigatório");
            if (skus == null || skus.isEmpty()) {
                throw new IllegalArgumentException("skus: pelo menos um produto");
            }
            if (skus.size() > 20) {
                throw new IllegalArgumentException("skus: no máximo 20 produtos");
            }
            if (address == null || address.isBlank()) {
                throw new IllegalArgumentException("address é obrigatório");
            }
            skus = List.copyOf(skus);
        }
    }

    // ---------- a API ----------

    public static final class Api {
        private final Database db;

        public Api(Database db) {
            this.db = db;
        }

        public String list(String customerId, ApiVersion v) {
            List<Order> orders = db.ordersOf(customerId);
            Map<String, Tracking> tracking = db.trackingsOf(orders.stream()
                    .filter(o -> o.status() == Order.Status.ENVIADO).map(Order::id).toList());
            return Json.write(orders.stream().map(o -> summary(o, tracking.get(o.id()), v)).toList());
        }

        public OrderDetail detailView(String id) {
            Order o = db.orderById(id);
            var products = db.productsIn(o.items().stream().map(OrderItem::sku).distinct().toList());
            Tracking t = o.status() == Order.Status.ENVIADO ? db.trackingOf(id).orElse(null) : null;
            return OrderViews.detail(o, products, t);
        }

        public String detail(String id) {
            return Json.write(detailView(id));
        }

        /** 400 para chave a mais (Json.read) ou entrada inválida (construtor compacto). */
        public Order place(Map<String, Object> body) {
            PlaceOrder req = Json.read(body, PlaceOrder.class);
            var products = db.productsIn(req.skus());
            Order o = new Order();
            o.setId("P-2001");
            o.setPlacedAt("2026-12-20");
            o.setStatus(Order.Status.AGUARDANDO_PAGAMENTO);
            o.setCustomer(db.customer(req.customerId()));
            o.setAddress(req.address());
            o.setItems(req.skus().stream().map(s -> new OrderItem(s, 1, products.get(s).priceCents(), Lazy.loaded(products.get(s)))).toList());
            db.insert(o);
            return o;
        }
    }
}
