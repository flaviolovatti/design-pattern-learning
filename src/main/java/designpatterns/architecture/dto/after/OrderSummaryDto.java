package designpatterns.architecture.dto.after;

/**
 * Uma linha da tela "meus pedidos", e nada além dela. JavaBean clássico (construtor vazio, getters e setters),
 * sem comportamento: o DTO só carrega dados pela rede. O rastreio já vem resumido, para o app não pedir um por um.
 */
public class OrderSummaryDto {

    private String id;
    private String placedAt;
    private String status;
    private long totalCents;
    private int itemCount;
    private String trackingStatus;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlacedAt() { return placedAt; }
    public void setPlacedAt(String placedAt) { this.placedAt = placedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getTotalCents() { return totalCents; }
    public void setTotalCents(long totalCents) { this.totalCents = totalCents; }
    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }
    public String getTrackingStatus() { return trackingStatus; }
    public void setTrackingStatus(String trackingStatus) { this.trackingStatus = trackingStatus; }
}
