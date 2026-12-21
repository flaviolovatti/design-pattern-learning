package designpatterns.principles.dip.after;

import designpatterns.principles.dip.Config;
import designpatterns.principles.dip.CorreiosHttpClient;
import designpatterns.principles.dip.JadlogApi;
import designpatterns.principles.dip.ServerClock;
import designpatterns.principles.dip.after.domain.ShippingPolicy;
import designpatterns.principles.dip.after.domain.ShippingQuotes;
import designpatterns.principles.dip.after.infra.CorreiosQuotes;
import designpatterns.principles.dip.after.infra.JadlogQuotes;

/**
 * O único lugar que conhece as peças concretas e as monta. Trocar de transportadora é mudar uma linha aqui;
 * a regra não é editada nem recompilada.
 */
public final class CompositionRoot {

    private CompositionRoot() {
    }

    public static ShippingPolicy build(String carrier) {
        ShippingQuotes quotes = switch (carrier) {
            case "correios" -> new CorreiosQuotes(new CorreiosHttpClient(Config.CORREIOS_URL, Config.CORREIOS_TOKEN));
            case "jadlog" -> new JadlogQuotes(new JadlogApi(Config.JADLOG_KEY));
            default -> throw new IllegalArgumentException("transportadora desconhecida: " + carrier);
        };
        return new ShippingPolicy(ServerClock.clock(), quotes);   // em produção: Clock.system(ZONE)
    }
}
