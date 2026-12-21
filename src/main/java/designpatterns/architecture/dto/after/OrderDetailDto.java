package designpatterns.architecture.dto.after;

import java.util.List;

/**
 * A tela do pedido inteira numa resposta: cabeçalho, itens com o nome do produto e o rastreio.
 * Desenhado pelo que a tela mostra, não pelo formato das tabelas.
 */
public class OrderDetailDto {

    private String id;
    private String placedAt;
    private String status;
    private String customerName;
    private String address;
    private List<Line> items;
    private long discountCents;
    private long totalCents;
    private TrackingDto tracking;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlacedAt() { return placedAt; }
    public void setPlacedAt(String placedAt) { this.placedAt = placedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public List<Line> getItems() { return items; }
    public void setItems(List<Line> items) { this.items = items; }
    public long getDiscountCents() { return discountCents; }
    public void setDiscountCents(long discountCents) { this.discountCents = discountCents; }
    public long getTotalCents() { return totalCents; }
    public void setTotalCents(long totalCents) { this.totalCents = totalCents; }
    public TrackingDto getTracking() { return tracking; }
    public void setTracking(TrackingDto tracking) { this.tracking = tracking; }

    /** Um item como a tela mostra: nome, quantidade e preço. Sem custo, sem fornecedor. */
    public static class Line {
        private String name;
        private int qty;
        private long unitPriceCents;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getQty() { return qty; }
        public void setQty(int qty) { this.qty = qty; }
        public long getUnitPriceCents() { return unitPriceCents; }
        public void setUnitPriceCents(long unitPriceCents) { this.unitPriceCents = unitPriceCents; }
    }

    /** O rastreio que a cliente vê. Sem o custo do frete. */
    public static class TrackingDto {
        private String carrier;
        private String code;
        private String status;
        private String lastEvent;

        public String getCarrier() { return carrier; }
        public void setCarrier(String carrier) { this.carrier = carrier; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getLastEvent() { return lastEvent; }
        public void setLastEvent(String lastEvent) { this.lastEvent = lastEvent; }
    }
}
