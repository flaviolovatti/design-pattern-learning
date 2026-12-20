package designpatterns.behavioral.interpreter;

import java.util.Set;

/** O contexto que as regras leem: o carrinho no momento do checkout. */
public record Cart(String customer, long subtotalCents, int items, String uf, Set<String> categories,
                   boolean vip, boolean firstPurchase) {
}
