package designpatterns.architecture.identitymap;

/**
 * O cliente como objeto de domínio mutável: o checkout muda o endereço, a fidelidade credita pontos.
 * Usado pelo before e pelo after; o que muda entre eles é só o mapper que o carrega.
 */
public final class Customer {

    private final String id;
    private final String name;
    private String address;
    private int points;

    public Customer(String id, String name, String address, int points) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.points = points;
    }

    public void changeAddress(String newAddress) {
        address = newAddress;
    }

    public void addPoints(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("crédito precisa ser positivo");
        }
        points += n;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String address() { return address; }
    public int points() { return points; }
}
