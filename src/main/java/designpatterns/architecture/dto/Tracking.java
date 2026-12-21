package designpatterns.architecture.dto;

/** Rastreio da transportadora. O custo do frete é interno. */
public final class Tracking {

    private final String orderId;
    private final String carrier;
    private final String code;
    private final String status;
    private final String lastEvent;
    private final long carrierCostCents;

    public Tracking(String orderId, String carrier, String code, String status, String lastEvent, long carrierCostCents) {
        this.orderId = orderId;
        this.carrier = carrier;
        this.code = code;
        this.status = status;
        this.lastEvent = lastEvent;
        this.carrierCostCents = carrierCostCents;
    }

    public String orderId() { return orderId; }
    public String carrier() { return carrier; }
    public String code() { return code; }
    public String status() { return status; }
    public String lastEvent() { return lastEvent; }
    public long carrierCostCents() { return carrierCostCents; }
}
