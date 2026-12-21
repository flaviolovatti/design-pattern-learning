package designpatterns.architecture.identitymap;

/** O que os serviços pedem ao mapper de clientes. Implementado com e sem Identity Map. */
public interface CustomerFinder {

    Customer find(String id);

    /** Grava a linha inteira (nome, endereço, pontos), como um mapper costuma fazer. */
    void save(Customer customer);
}
