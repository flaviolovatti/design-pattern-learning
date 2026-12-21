package designpatterns.principles.dip.after.infra;

import designpatterns.principles.dip.CorreiosHttpClient;
import designpatterns.principles.dip.after.domain.ShippingQuotes;

/** Adaptador: implementa a interface do domínio com o cliente dos Correios. A dependência aponta para o domínio. */
public final class CorreiosQuotes implements ShippingQuotes {

    private final CorreiosHttpClient client;

    public CorreiosQuotes(CorreiosHttpClient client) {
        this.client = client;
    }

    @Override
    public long quoteCents(String cep, int weightGrams) {
        try {
            return client.cotar(cep, weightGrams).valorCentavos();
        } catch (CorreiosHttpClient.CorreiosTimeout e) {
            throw new Unavailable(e.getMessage());
        }
    }

    @Override
    public String carrier() {
        return "Correios";
    }
}
