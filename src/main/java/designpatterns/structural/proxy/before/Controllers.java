package designpatterns.structural.proxy.before;

import designpatterns.structural.proxy.Catalog;
import designpatterns.structural.proxy.RemoteCatalog;

/**
 * ANTES: os clientes criam o catálogo real e fazem a checagem de permissão por conta própria.
 *
 * <ul>
 *   <li>O controller conecta ao serviço no construtor. Até o health check, que nunca usa o catálogo,
 *       paga os 200 ms de conexão na subida.</li>
 *   <li>A regra "só ADMIN altera preço" está copiada no controller web. O job noturno não copiou.</li>
 * </ul>
 */
public final class Controllers {

    private Controllers() {
    }

    public static final class WebController {
        private final Catalog catalog = new RemoteCatalog();     // conexão ansiosa

        public String health() {
            return "OK";
        }

        public String changePrice(String role, String sku, long cents) {
            if (!role.equals("ADMIN")) return "403";
            catalog.updatePrice(sku, cents);
            return "200";
        }

        public Catalog catalog() {
            return catalog;
        }
    }

    public static final class NightlyRepricingJob {
        private final Catalog catalog = new RemoteCatalog();

        public void run(String role) {
            catalog.updatePrice("CABO-02", 1);                    // esqueceu a checagem
        }

        public Catalog catalog() {
            return catalog;
        }
    }
}
