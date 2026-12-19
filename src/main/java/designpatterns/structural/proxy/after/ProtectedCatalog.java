package designpatterns.structural.proxy.after;

import designpatterns.structural.proxy.Catalog;

import java.util.function.Supplier;

/**
 * DEPOIS (2): proxy de proteção. Controla o <em>acesso</em> ao objeto real.
 * A regra de permissão sai dos clientes e passa a ser uma propriedade do objeto que eles recebem.
 *
 * <p>Estruturalmente é igual a um decorador (mesma interface, guarda o real, repassa).
 * A diferença é de intenção: o decorador <em>acrescenta</em> comportamento; o proxy <em>controla</em>
 * quando, se e como o real é alcançado (criação adiada, permissão, rede, cache).
 */
public final class ProtectedCatalog implements Catalog {

    private final Catalog real;
    private final Supplier<String> currentRole;

    public ProtectedCatalog(Catalog real, Supplier<String> currentRole) {
        this.real = real;
        this.currentRole = currentRole;
    }

    @Override
    public Product find(String sku) {
        return real.find(sku);                     // leitura liberada
    }

    @Override
    public void updatePrice(String sku, long cents) {
        String role = currentRole.get();
        if (!"ADMIN".equals(role)) throw new SecurityException("updatePrice exige ADMIN (atual: " + role + ")");
        if (cents <= 0) throw new IllegalArgumentException("preço precisa ser positivo");
        real.updatePrice(sku, cents);
    }
}
