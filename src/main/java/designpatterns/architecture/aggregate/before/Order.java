package designpatterns.architecture.aggregate.before;

import designpatterns.architecture.aggregate.Coupon;

import java.util.ArrayList;
import java.util.List;

/**
 * Pedido anêmico: só dados. As regras moram nos serviços, cada uma num lugar, e o total é um campo
 * que alguém precisa lembrar de recalcular.
 */
public class Order {
    public String id;
    public Customer customer;
    public List<OrderItem> items = new ArrayList<>();
    public Coupon coupon;
    public long discountCents;
    public long totalCents;
    public long chargedCents;
    public String status = "ABERTO";
}
