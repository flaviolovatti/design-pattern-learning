package designpatterns.architecture.ports.modern;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.Database;
import designpatterns.architecture.ports.MailServer;
import designpatterns.architecture.ports.PagaFacilSdk;
import designpatterns.architecture.ports.PixNowApi;
import designpatterns.architecture.ports.modern.Checkout.Charge;
import designpatterns.architecture.ports.modern.Checkout.Command;
import designpatterns.architecture.ports.modern.Checkout.Item;
import designpatterns.architecture.ports.modern.Checkout.Outcome;
import designpatterns.architecture.ports.modern.Checkout.Payment;
import designpatterns.architecture.ports.modern.Checkout.Ports;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Os adaptadores do lado de fora: de entrada (HTTP e CSV, cada um um switch exaustivo sobre o
 * desfecho) e de saída (gateways como lambdas, o banco e o SMTP), mais a raiz de composição.
 */
public final class Adapters {

    private Adapters() {
    }

    // ── entrada ──────────────────────────────────────────────────────────────
    public static Command fromForm(Map<String, String> form) {
        Map<String, Integer> items = new LinkedHashMap<>();
        for (String part : form.get("items").split(",")) {
            String[] kv = part.split(":");
            items.put(kv[0], Integer.parseInt(kv[1]));
        }
        return new Command(form.get("customer"), form.get("email"), items, form.get("token"));
    }

    /** Sem default: se o núcleo ganhar um desfecho novo, isto para de compilar até alguém tratar. */
    public static String http(Outcome o) {
        return switch (o) {
            case Outcome.Placed(var id, var total) -> "201 Created · pedido " + id + " · " + brl(total);
            case Outcome.OutOfStock(var sku, var has, var wants) -> "409 Conflict · " + sku + ": " + has + " de " + wants;
            case Outcome.Declined d -> "402 Payment Required · pagamento recusado";
            case Outcome.Unavailable(var provider) -> "503 Service Unavailable · " + provider + " fora do ar";
            case Outcome.NeedsReview(var total) -> "202 Accepted · " + brl(total) + " em análise antifraude";
        };
    }

    public static String csv(Outcome o) {
        return switch (o) {
            case Outcome.Placed(var id, var total) -> id + " · " + brl(total);
            case Outcome.OutOfStock(var sku, var has, var wants) -> "sem estoque de " + sku;
            case Outcome.Declined d -> "recusado";
            case Outcome.Unavailable u -> "gateway fora, fica para a próxima rodada";
            case Outcome.NeedsReview r -> "separado para o antifraude";
        };
    }

    // ── saída ────────────────────────────────────────────────────────────────
    public static Charge pagaFacil(PagaFacilSdk sdk) {
        return (token, cents) -> {
            try {
                Map<String, String> r = sdk.charge(token, BigDecimal.valueOf(cents, 2));
                return "APPROVED".equals(r.get("status"))
                        ? new Payment.Approved(r.get("transaction_id")) : new Payment.Refused();
            } catch (IllegalStateException e) {
                return new Payment.Down("PagaFácil");
            }
        };
    }

    public static Charge pixNow(PixNowApi api) {
        return (token, cents) -> {
            PixNowApi.Response r = api.cobrar(token, cents);
            return switch (r.status()) {
                case 201 -> new Payment.Approved(r.txid());
                case 402 -> new Payment.Refused();
                default -> new Payment.Down("PixNow");
            };
        };
    }

    /** A raiz de composição: a configuração vira um valor, e o switch escolhe o gateway. */
    public static Ports production(Database db, String gateway, PagaFacilSdk pagaFacil, PixNowApi pixNow, MailServer mail) {
        Charge charge = switch (gateway) {
            case "pagafacil" -> pagaFacil(pagaFacil);
            case "pixnow" -> pixNow(pixNow);
            default -> throw new IllegalArgumentException("gateway desconhecido: " + gateway);
        };
        return new Ports(
                sku -> new Item(db.selectPrice(sku), db.selectStock(sku)),
                charge,
                (sku, qty) -> db.updateStock(sku, -qty),
                (c, total) -> db.insertOrder(c.customer(), total),
                (email, id, total) -> mail.send(email, "Pedido " + id + " confirmado: " + brl(total)));
    }

    /** Para testes: as cinco portas em memória, cada uma uma lambda. O log mostra o que o núcleo pediu. */
    public static Ports inMemory(Map<String, Integer> stock, Map<String, Long> prices, Charge charge, List<String> log) {
        Map<String, Integer> shelf = new LinkedHashMap<>(stock);
        int[] saved = {0};
        return new Ports(
                sku -> new Item(prices.get(sku), shelf.getOrDefault(sku, 0)),
                charge,
                (sku, qty) -> {
                    shelf.merge(sku, -qty, Integer::sum);
                    log.add("reservou " + qty + " " + sku);
                },
                (c, total) -> "T-" + (++saved[0]),
                (email, id, total) -> log.add("avisou " + email));
    }
}
