package designpatterns.architecture.ports.after;

import designpatterns.architecture.ports.Database;
import designpatterns.architecture.ports.MailServer;
import designpatterns.architecture.ports.PagaFacilSdk;
import designpatterns.architecture.ports.PixNowApi;
import designpatterns.architecture.ports.after.adapters.PagaFacilPaymentAdapter;
import designpatterns.architecture.ports.after.adapters.PixNowPaymentAdapter;
import designpatterns.architecture.ports.after.adapters.SmtpNotifier;
import designpatterns.architecture.ports.after.adapters.SqlInventory;
import designpatterns.architecture.ports.after.adapters.SqlOrderStore;
import designpatterns.architecture.ports.after.core.CheckoutUseCase;
import designpatterns.architecture.ports.after.core.PaymentGateway;
import designpatterns.architecture.ports.after.core.PlaceOrder;

/**
 * A raiz de composição: o único lugar que conhece núcleo e adaptadores ao mesmo tempo.
 * É aqui (e só aqui) que a configuração escolhe o gateway.
 */
public final class Wiring {

    private Wiring() {
    }

    public static CheckoutUseCase production(Database db, PaymentGateway gateway, MailServer mail) {
        return new PlaceOrder(new SqlInventory(db), gateway, new SqlOrderStore(db), new SmtpNotifier(mail));
    }

    public static PaymentGateway gateway(String name, PagaFacilSdk pagaFacil, PixNowApi pixNow) {
        return switch (name) {
            case "pagafacil" -> new PagaFacilPaymentAdapter(pagaFacil);
            case "pixnow" -> new PixNowPaymentAdapter(pixNow);
            default -> throw new IllegalArgumentException("gateway desconhecido: " + name);
        };
    }
}
