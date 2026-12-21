package designpatterns.principles.dip.after.infra;

import designpatterns.principles.dip.JadlogApi;
import designpatterns.principles.dip.after.domain.ShippingQuotes;

import java.math.BigDecimal;

/** Adaptador da Jadlog: converte gramas em kg e "32,90" em centavos. Nenhuma regra de negócio aqui. */
public final class JadlogQuotes implements ShippingQuotes {

    private final JadlogApi api;

    public JadlogQuotes(JadlogApi api) {
        this.api = api;
    }

    @Override
    public long quoteCents(String cep, int weightGrams) {
        JadlogApi.Response r = api.quote(new JadlogApi.Request(cep.replace("-", ""), weightGrams / 1000.0));
        return new BigDecimal(r.price().replace(",", ".")).movePointRight(2).longValueExact();
    }

    @Override
    public String carrier() {
        return "Jadlog";
    }
}
