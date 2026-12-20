package designpatterns.architecture.ports.after.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** O pedido já traduzido: nada de formulário, linha de CSV ou JSON aqui dentro. */
public record PlaceOrderCommand(String customer, String email, Map<String, Integer> items, String paymentToken) {

    public PlaceOrderCommand {
        items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
    }
}
