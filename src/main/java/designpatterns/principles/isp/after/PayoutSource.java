package designpatterns.principles.isp.after;

/** Papel: extrato de repasse por API. */
public interface PayoutSource {

    long payoutCents(String month);
}
