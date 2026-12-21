package designpatterns.architecture.identitymap.after;

import designpatterns.architecture.identitymap.Customer;
import designpatterns.architecture.identitymap.CustomerFinder;
import designpatterns.architecture.identitymap.Database;

/**
 * Anti-exemplo: o mesmo mapper com um mapa estático, vivendo entre requisições.
 * Vira um cache sem invalidação: não vê o que outro processo gravou e só cresce.
 */
public final class GlobalCustomerMapper implements CustomerFinder {

    private static final IdentityMap<Customer> SHARED = new IdentityMap<>();

    private final CustomerMapper delegate;

    public GlobalCustomerMapper(Database db) {
        this.delegate = new CustomerMapper(db, SHARED);
    }

    @Override
    public Customer find(String id) {
        return delegate.find(id);
    }

    @Override
    public void save(Customer customer) {
        delegate.save(customer);
    }

    public static int cached() {
        return SHARED.size();
    }

    /** Só para a demo recomeçar do zero; em produção ninguém lembra de chamar isto. */
    public static void clearForDemo() {
        SHARED.clear();
    }
}
