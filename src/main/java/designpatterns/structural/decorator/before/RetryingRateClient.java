package designpatterns.structural.decorator.before;

import designpatterns.structural.decorator.RemoteRateApi;

import java.io.IOException;

/** Retry por herança: só funciona em cima de {@link HttpRateClient}, nunca em cima de outro cliente. */
public class RetryingRateClient extends HttpRateClient {

    public RetryingRateClient(RemoteRateApi api) {
        super(api);
    }

    @Override
    public double rate(String currency) throws Exception {
        IOException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return super.rate(currency);
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }
}
