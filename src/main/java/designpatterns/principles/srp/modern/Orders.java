package designpatterns.principles.srp.modern;

import designpatterns.principles.srp.Sample.RawOrder;

import java.util.List;

/** Moderno: os dados do pedido como records imutáveis. Os fatos compartilhados (cobrado, cupom) são métodos do record. */
public final class Orders {

    private Orders() {
    }

    public record Line(String sku, int qty, long priceCents, long couponCents) {
        public long gross() { return qty * priceCents; }
        public long charged() { return gross() - couponCents; }
    }

    public record Order(String id, String email, List<Line> lines) {
        public Order {
            lines = List.copyOf(lines);
        }

        public long charged() { return lines.stream().mapToLong(Line::charged).sum(); }
        public long coupon() { return lines.stream().mapToLong(Line::couponCents).sum(); }

        public static Order from(RawOrder r) {
            return new Order(r.id(), r.email(),
                    r.lines().stream().map(l -> new Line(l.sku(), l.qty(), l.priceCents(), l.couponCents())).toList());
        }
    }
}
