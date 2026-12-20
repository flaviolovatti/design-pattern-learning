package designpatterns.architecture.ports.after.testing;

import designpatterns.architecture.ports.after.core.Inventory;
import designpatterns.architecture.ports.after.core.Notifier;
import designpatterns.architecture.ports.after.core.OrderStore;
import designpatterns.architecture.ports.after.core.PaymentGateway;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptadores de teste: implementam as mesmas portas em memória. Com eles o núcleo roda inteiro
 * sem banco, sem rede e sem mandar e-mail para ninguém, em milissegundos.
 */
public final class Fakes {

    private Fakes() {
    }

    public static final class InMemoryInventory implements Inventory {
        private final Map<String, Integer> stock;
        private final Map<String, Long> prices;

        public InMemoryInventory(Map<String, Integer> stock, Map<String, Long> prices) {
            this.stock = new LinkedHashMap<>(stock);
            this.prices = Map.copyOf(prices);
        }

        @Override
        public int available(String sku) {
            return stock.getOrDefault(sku, 0);
        }

        @Override
        public long unitPriceCents(String sku) {
            return prices.get(sku);
        }

        @Override
        public void reserve(String sku, int quantity) {
            stock.merge(sku, -quantity, Integer::sum);
        }
    }

    /** Aprova tudo, menos "tok_recusado"; com offline, responde UNAVAILABLE. Anota o que cobrou. */
    public static final class FakePaymentGateway implements PaymentGateway {
        public boolean offline;
        public final List<Long> charged = new ArrayList<>();

        @Override
        public Charge charge(String paymentToken, long amountCents) {
            if (offline) {
                return new Charge(Status.UNAVAILABLE, null);
            }
            if ("tok_recusado".equals(paymentToken)) {
                return new Charge(Status.DECLINED, null);
            }
            charged.add(amountCents);
            return new Charge(Status.APPROVED, "fake_" + charged.size());
        }
    }

    public static final class InMemoryOrderStore implements OrderStore {
        public final List<String> saved = new ArrayList<>();

        @Override
        public String save(String customer, long totalCents, Map<String, Integer> items) {
            saved.add(customer);
            return "T-" + saved.size();
        }
    }

    public static final class RecordingNotifier implements Notifier {
        public final List<String> messages = new ArrayList<>();

        @Override
        public void orderConfirmed(String email, String orderId, long totalCents) {
            messages.add(email + " " + orderId);
        }
    }
}
