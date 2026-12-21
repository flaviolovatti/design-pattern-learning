package designpatterns.principles.dip.before;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Config;
import designpatterns.principles.dip.JadlogApi;
import designpatterns.principles.dip.Promise;
import designpatterns.principles.dip.ServerClock;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A mesma regra, copiada para atender a Jadlog no Nordeste: como a regra dependia do cliente
 * dos Correios, trocar de transportadora foi copiar a classe. A cópia é de antes de o frete grátis
 * subir para R$ 299.
 */
public final class ShippingPromiseJadlog {

    public Promise promise(Cart cart) {
        LocalDateTime now = LocalDateTime.now(ServerClock.clock());
        boolean today = now.toLocalTime().isBefore(Config.CUTOFF);
        var shipDate = today ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        if (cart.totalCents() >= 19_900) {                      // copiado quando o limite era R$ 199
            return new Promise(shipDate, today, 0, "frete grátis");
        }
        JadlogApi jadlog = new JadlogApi(Config.JADLOG_KEY);
        JadlogApi.Response r = jadlog.quote(new JadlogApi.Request(cart.cep().replace("-", ""), cart.weightGrams() / 1000.0));
        long cents = new BigDecimal(r.price().replace(",", ".")).movePointRight(2).longValueExact();
        return new Promise(shipDate, today, cents, "Jadlog");
    }
}
