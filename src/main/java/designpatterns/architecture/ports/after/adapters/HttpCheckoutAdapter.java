package designpatterns.architecture.ports.after.adapters;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.after.core.CheckoutUseCase;
import designpatterns.architecture.ports.after.core.OrderResult;
import designpatterns.architecture.ports.after.core.PlaceOrderCommand;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adaptador de entrada (driving): traduz o formulário do site num comando e o resultado num
 * status HTTP. Não tem regra: se o frete mudar, este arquivo não muda.
 */
public final class HttpCheckoutAdapter {

    private final CheckoutUseCase checkout;

    public HttpCheckoutAdapter(CheckoutUseCase checkout) {
        this.checkout = checkout;
    }

    public String post(Map<String, String> form) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (String part : form.get("items").split(",")) {
            String[] kv = part.split(":");
            items.put(kv[0], Integer.parseInt(kv[1]));
        }
        OrderResult r = checkout.place(
                new PlaceOrderCommand(form.get("customer"), form.get("email"), items, form.get("token")));
        return switch (r.status()) {
            case PLACED -> "201 Created · pedido " + r.orderId() + " · " + brl(r.totalCents());
            case OUT_OF_STOCK -> "409 Conflict · sem estoque: " + r.detail();
            case DECLINED -> "402 Payment Required · pagamento recusado";
            case PAYMENT_UNAVAILABLE -> "503 Service Unavailable · tente de novo em instantes";
        };
    }
}
