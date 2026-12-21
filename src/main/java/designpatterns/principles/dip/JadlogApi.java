package designpatterns.principles.dip;

import java.util.Locale;

/** SDK da Jadlog, de mentira: outra assinatura, peso em kg e preço em reais como texto. 420 ms por cotação. */
public final class JadlogApi {

    public record Request(String zip, double kg) { }

    public record Response(String price, String service) { }

    public JadlogApi(String apiKey) {
    }

    public Response quote(Request request) {
        Network.spend(420);
        long cents = 1_490 + Math.round(request.kg() * 10) * 150L;
        return new Response(String.format(Locale.forLanguageTag("pt-BR"), "%.2f", cents / 100.0), ".PACKAGE");
    }
}
