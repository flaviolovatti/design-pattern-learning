package designpatterns.principles.isp;

import java.util.ArrayList;
import java.util.List;

/**
 * A API de um marketplace, de mentira: guarda as reclamações abertas, os estornos feitos e um log
 * de cada chamada. É por esse log que a demo sabe se um método faz alguma coisa de verdade.
 */
public final class MarketplaceApi {

    private final String name;
    private final List<String> calls = new ArrayList<>();
    private final List<ReturnRequest> openClaims = new ArrayList<>();
    private final List<ReturnRequest> refunded = new ArrayList<>();
    private final List<MarketOrder> orders = new ArrayList<>();

    public MarketplaceApi(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    /** Registra uma chamada qualquer (PUT /items, POST /campaigns...). */
    public void call(String op) {
        calls.add(op);
    }

    public List<ReturnRequest> listClaims() {
        call("GET /claims");
        return List.copyOf(openClaims);
    }

    public void refund(ReturnRequest r) {
        call("POST /claims/" + r.id() + "/refund");
        openClaims.remove(r);
        refunded.add(r);
    }

    public List<MarketOrder> listOrders() {
        call("GET /orders");
        return List.copyOf(orders);
    }

    public void addClaim(ReturnRequest r) {
        openClaims.add(r);
    }

    public void addOrder(MarketOrder o) {
        orders.add(o);
    }

    public int callCount() {
        return calls.size();
    }

    public List<String> calls() {
        return List.copyOf(calls);
    }

    public List<ReturnRequest> openClaims() {
        return List.copyOf(openClaims);
    }

    public List<ReturnRequest> refunded() {
        return List.copyOf(refunded);
    }
}
