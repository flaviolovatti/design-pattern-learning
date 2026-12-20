package designpatterns.architecture.ports.before;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.Database;
import designpatterns.architecture.ports.MailServer;
import designpatterns.architecture.ports.PagaFacilSdk;
import designpatterns.architecture.ports.PixNowApi;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * O controller HTTP do checkout. A regra de negócio (estoque, frete, cobrar antes de reservar)
 * mora aqui dentro, misturada com o parse do formulário, o SQL, o SDK do gateway e o SMTP.
 * Para testar o frete é preciso banco, gateway no ar e um servidor de e-mail.
 */
public final class CheckoutController {

    private final Database db;
    private final PagaFacilSdk pagaFacil;
    private final PixNowApi pixNow;
    private final MailServer mail;

    public CheckoutController(Database db, PagaFacilSdk pagaFacil, PixNowApi pixNow, MailServer mail) {
        this.db = db;
        this.pagaFacil = pagaFacil;
        this.pixNow = pixNow;
        this.mail = mail;
    }

    public String post(Map<String, String> form) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (String part : form.get("items").split(",")) {
            String[] kv = part.split(":");
            items.put(kv[0], Integer.parseInt(kv[1]));
        }
        long subtotal = 0;
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            if (db.selectStock(e.getKey()) < e.getValue()) {
                return "409 Conflict · sem estoque: " + e.getKey();
            }
            subtotal += db.selectPrice(e.getKey()) * e.getValue();
        }
        long total = subtotal >= 20000 ? subtotal : subtotal + 1990;   // frete grátis a partir de R$ 200

        if (Config.gateway.equals("pixnow")) {
            PixNowApi.Response r = pixNow.cobrar(form.get("token"), total);
            if (r.status() == 402) {
                return "402 Payment Required · pagamento recusado";
            }
            if (r.status() != 201) {
                return "503 Service Unavailable · tente de novo em instantes";
            }
        } else {
            // o SDK lança exceção quando está fora do ar; ninguém tratou: vira 500
            Map<String, String> r = pagaFacil.charge(form.get("token"), BigDecimal.valueOf(total, 2));
            if (!"APPROVED".equals(r.get("status"))) {
                return "402 Payment Required · pagamento recusado";
            }
        }
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            db.updateStock(e.getKey(), -e.getValue());
        }
        String id = db.insertOrder(form.get("customer"), total);
        mail.send(form.get("email"), "Pedido " + id + " confirmado: " + brl(total));
        return "201 Created · pedido " + id + " · " + brl(total);
    }
}
