package designpatterns.architecture.dto.after;

import java.util.List;

/**
 * O que o app pode mandar para criar um pedido: cliente, produtos e endereço. Status, desconto e total
 * não existem aqui, então não há como mandá-los; o binder recusa qualquer chave a mais.
 */
public class PlaceOrderRequest {

    private String customerId;
    private List<String> skus;
    private String address;

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public List<String> getSkus() { return skus; }
    public void setSkus(List<String> skus) { this.skus = skus; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
