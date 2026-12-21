package designpatterns.principles.isp.after;

import designpatterns.principles.isp.Backoffice;
import designpatterns.principles.isp.MarketplaceApi;

import java.util.List;

/**
 * A montagem: cada job recebe a lista do papel que usa. List.of(feira, mega) como List&lt;ReturnsHandler&gt;
 * não compila; o que a FeiraLocal não faz por API fica visível em {@link #withoutReturns()}.
 */
public final class Wiring {

    public final MegaMarket mega;
    public final FeiraLocal feira;
    public final Vitrine vitrine;
    public final Backoffice backoffice = new Backoffice();

    public Wiring(MarketplaceApi megaApi, MarketplaceApi feiraApi, MarketplaceApi vitrineApi) {
        mega = new MegaMarket(megaApi);
        feira = new FeiraLocal(feiraApi);
        vitrine = new Vitrine(vitrineApi);
    }

    /** Todo canal publica catálogo: é o denominador comum. */
    public List<CatalogPublisher> all() {
        return List.of(feira, vitrine, mega);
    }

    public List<ReturnsHandler> returnsHandlers() {
        return List.of(mega);
    }

    public List<StockSync> stockSyncs() {
        return List.of(feira, mega);
    }

    /** Canais cujas devoluções o atendimento trata no painel do próprio marketplace. */
    public List<String> withoutReturns() {
        return all().stream().filter(c -> !(c instanceof ReturnsHandler)).map(c -> c.getClass().getSimpleName()).toList();
    }

    public ReturnsJob returnsJob() {
        return new ReturnsJob(backoffice);
    }
}
