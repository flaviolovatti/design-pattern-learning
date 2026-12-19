package designpatterns.structural.facade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Os subsistemas do checkout. Cada um é razoável sozinho; o difícil é a coreografia entre eles:
 * a ordem certa, o que desfazer quando um passo falha, e quais falhas podem ser ignoradas.
 * Compartilhados pelas três versões.
 */
public final class Subsystems {

    private Subsystems() {
    }

    public static final List<String> log = new ArrayList<>();

    public static final class Inventory {
        public final Map<String, Integer> reserved = new HashMap<>();
        private final Map<String, Integer> stock = new HashMap<>(Map.of("FONE-01", 5, "CABO-02", 50));

        public String reserve(String sku, int qty) {
            int available = stock.getOrDefault(sku, 0) - reserved.getOrDefault(sku, 0);
            if (available < qty) throw new IllegalStateException("sem estoque de " + sku);
            reserved.merge(sku, qty, Integer::sum);
            log.add("estoque: reservou " + qty + "× " + sku);
            return "RES-" + sku + "-" + qty;
        }

        public void release(String sku, int qty) {
            reserved.merge(sku, -qty, Integer::sum);
            log.add("estoque: liberou " + qty + "× " + sku);
        }

        public int reservedUnits() {
            return reserved.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    public static final class Payments {
        public String charge(String card, long cents) {
            if (card.endsWith("0000")) throw new IllegalStateException("cartão recusado: saldo insuficiente");
            log.add("pagamento: capturou " + designpatterns.common.Console.brl(cents));
            return "PAY-" + cents;
        }

        public void refund(String paymentId) {
            log.add("pagamento: estornou " + paymentId);
        }
    }

    public static final class Shipping {
        public String createLabel(String address) {
            if (address.isBlank()) throw new IllegalStateException("endereço vazio");
            log.add("frete: etiqueta gerada para " + address);
            return "BR" + Math.abs(address.hashCode() % 1_000_000);
        }
    }

    public static final class Invoicing {
        public boolean sefazDown;

        public String issue(String paymentId, long cents) {
            if (sefazDown) throw new IllegalStateException("SEFAZ indisponível");
            log.add("fiscal: NF-e emitida para " + paymentId);
            return "NFE-" + paymentId.substring(4);
        }
    }

    public static final class Mailer {
        public boolean smtpDown;

        public void send(String to, String text) {
            if (smtpDown) throw new IllegalStateException("SMTP fora do ar");
            log.add("e-mail: \"" + text + "\" para " + to);
        }
    }

    /** Agrupa uma instância de cada, para as demos montarem o mundo de uma vez. */
    public record World(Inventory inventory, Payments payments, Shipping shipping, Invoicing invoicing, Mailer mailer) {
        public static World fresh() {
            log.clear();
            return new World(new Inventory(), new Payments(), new Shipping(), new Invoicing(), new Mailer());
        }
    }
}
