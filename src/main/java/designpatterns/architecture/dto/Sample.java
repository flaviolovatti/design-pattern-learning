package designpatterns.architecture.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Os dados da demo (e do simulador da página): 12 produtos, a cliente C-7 com 20 pedidos (P-1001 a P-1020)
 * e o rastreio dos pedidos enviados. P-1007 cancelado; a cada 3 pedidos um ENVIADO; o resto PAGO.
 */
public final class Sample {

    private Sample() {
    }

    public static final String CUSTOMER = "C-7";

    static final String[] NAMES = {
            "Cabo USB-C", "Mouse sem fio", "Hub USB-C", "Fone Bluetooth", "Teclado mecânico", "Webcam Full HD",
            "Carregador 65 W", "Suporte articulado", "SSD 1 TB", "Headset gamer", "Caixa de som", "Roteador Wi-Fi 6"};

    public static Database database() {
        Database db = new Database();
        for (int k = 0; k < NAMES.length; k++) {
            long price = 4_990 + k * 2_500L;
            db.put(new Product("SKU-" + (101 + k), NAMES[k], price, price * 55 / 100, "F-" + (k % 3 + 1)));
        }
        Customer c = new Customer(CUSTOMER, "Marina Souza", "marina@exemplo.com", "123.456.789-09",
                "$2a$10$N9qo8uLOickgx2ZMRZoMye");
        db.put(c);
        List<Order> mine = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String id = "P-" + (1000 + i);
            int n = 1 + (i + 1) % 3;
            List<OrderItem> its = new ArrayList<>();
            long total = 0;
            int count = 0;
            for (int j = 1; j <= n; j++) {
                String sku = "SKU-" + (101 + (i * 5 + j * 3) % 12);
                int qty = 1 + (i + j) % 2;
                long price = 4_990 + ((i * 5 + j * 3) % 12) * 2_500L;
                its.add(new OrderItem(sku, qty, price, Lazy.of(() -> db.product(sku))));
                total += qty * price;
                count += qty;
            }
            Order.Status status = i == 7 ? Order.Status.CANCELADO : i % 3 == 0 ? Order.Status.ENVIADO : Order.Status.PAGO;
            String notes = i % 4 == 2 ? "reclamou do atraso; oferecer cupom" : null;
            Order o = new Order(id, String.format("2026-11-%02d", i), status, c, "Rua das Flores, " + (10 + i),
                    Lazy.of(() -> db.itemsOf(id)), 0, total, count, (i * 37) % 100, notes);
            db.put(o, its);
            mine.add(o);
            if (status == Order.Status.ENVIADO) {
                db.put(new Tracking(id, "RápidoLog", "RL" + (900_000 + i * 1_371), "em trânsito",
                        "saiu do centro de distribuição de Cajamar", 1_890 + i * 10L));
            }
        }
        c.orders(Lazy.of(() -> {
            db.ordersOf(CUSTOMER);
            return mine;
        }));
        db.resetStats();
        return db;
    }
}
