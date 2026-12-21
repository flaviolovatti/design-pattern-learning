package designpatterns.principles.dip.before;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Config;
import designpatterns.principles.dip.CorreiosHttpClient;
import designpatterns.principles.dip.CorreiosHttpClient.CorreiosTimeout;
import designpatterns.principles.dip.Promise;
import designpatterns.principles.dip.ServerClock;

import java.time.LocalDateTime;

/**
 * A regra de prazo e frete do checkout (alto nível) presa aos detalhes (baixo nível):
 * lê o relógio da máquina, cria o cliente dos Correios e lê a Config global, tudo por dentro.
 */
public final class ShippingPromise {

    public Promise promise(Cart cart) {
        LocalDateTime now = LocalDateTime.now(ServerClock.clock());   // na vida real: LocalDateTime.now()
        boolean today = now.toLocalTime().isBefore(Config.CUTOFF);
        var shipDate = today ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        if (cart.totalCents() >= Config.FREE_SHIPPING_CENTS) {
            return new Promise(shipDate, today, 0, "frete grátis");
        }
        CorreiosHttpClient correios = new CorreiosHttpClient(Config.CORREIOS_URL, Config.CORREIOS_TOKEN);
        try {
            long cents = correios.cotar(cart.cep(), cart.weightGrams()).valorCentavos();
            return new Promise(shipDate, today, cents, "Correios");
        } catch (CorreiosTimeout e) {
            return new Promise(shipDate, today, Config.FIXED_TABLE_CENTS, "tabela fixa");
        }
    }
}
