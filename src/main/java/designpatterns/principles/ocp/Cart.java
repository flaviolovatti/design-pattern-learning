package designpatterns.principles.ocp;

import java.util.List;

/** O carrinho que chega ao checkout: itens e o frete já cotado. Valores em centavos. */
public record Cart(String id, String label, List<Item> items, long shippingCents) {

    public record Item(String sku, String name, String category, int qty, long unitCents) {
        public long lineCents() {
            return qty * unitCents;
        }
    }

    public Cart {
        items = List.copyOf(items);
    }

    public long subtotal() {
        return items.stream().mapToLong(Item::lineCents).sum();
    }
}
