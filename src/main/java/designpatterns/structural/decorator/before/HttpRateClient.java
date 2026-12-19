package designpatterns.structural.decorator.before;

import designpatterns.structural.decorator.RemoteRateApi;

/**
 * ANTES: cada comportamento extra vira uma subclasse. A base faz a chamada de rede.
 *
 * <p>Veja as outras classes deste pacote: para ter cache <em>e</em> retry é preciso
 * {@link CachingRetryingRateClient}, que herda de {@link RetryingRateClient}. Quer cache
 * sem retry? Outra subclasse. Log? Dobra o número de combinações. Com 4 comportamentos
 * opcionais são 2⁴ = 16 classes, e a ordem entre eles fica congelada na hierarquia.
 */
public class HttpRateClient {

    protected final RemoteRateApi api;

    public HttpRateClient(RemoteRateApi api) {
        this.api = api;
    }

    public double rate(String currency) throws Exception {
        return api.rate(currency);
    }
}
