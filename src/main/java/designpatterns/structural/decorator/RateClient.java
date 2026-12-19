package designpatterns.structural.decorator;

/**
 * O componente: busca a cotação de uma moeda em reais.
 * Uma interface pequena, de um método só, é o cenário ideal para decoradores:
 * cada camada nova precisa repassar só uma chamada.
 */
@FunctionalInterface
public interface RateClient {
    double rate(String currency) throws Exception;
}
