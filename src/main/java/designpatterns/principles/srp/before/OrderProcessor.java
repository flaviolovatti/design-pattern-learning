package designpatterns.principles.srp.before;

import static designpatterns.common.Console.brl;

import designpatterns.principles.srp.Database;
import designpatterns.principles.srp.MailServer;
import designpatterns.principles.srp.Sample.RawLine;
import designpatterns.principles.srp.Sample.RawOrder;

import java.util.List;
import java.util.Map;

/**
 * A classe faz-tudo: imposto e nota (fiscal), receita (financeiro), e-mail (marketing),
 * gravação e envio. Três equipes pedem mudanças neste arquivo, e todas passam por {@link #netAmount}.
 */
public class OrderProcessor {

    protected final RawOrder order;
    private final Database db;
    private final MailServer mail;

    public OrderProcessor(RawOrder order, Database db, MailServer mail) {
        this.order = order;
        this.db = db;
        this.mail = mail;
    }

    /** Helper compartilhado: o valor da linha depois do cupom. Usado pelo imposto, pela receita e pelo e-mail. */
    protected long netAmount(RawLine l) {
        return l.qty() * l.priceCents() - l.couponCents();
    }

    // ---------- fiscal ----------
    /** ICMS de 18% sobre o total do pedido, arredondado uma vez. */
    public long taxCents() {
        long base = order.lines().stream().mapToLong(this::netAmount).sum();
        return (base * 18 + 50) / 100;
    }

    public String invoice() {
        long base = order.lines().stream().mapToLong(this::netAmount).sum();
        return "NF " + order.id() + " · base " + brl(base) + " · ICMS " + brl(taxCents());
    }

    // ---------- financeiro ----------
    /** O valor do pedido que entra na receita do dia. */
    public long revenueCents() {
        return order.lines().stream().mapToLong(this::netAmount).sum();
    }

    public static long dailyRevenueCents(List<? extends OrderProcessor> processors) {
        return processors.stream().mapToLong(OrderProcessor::revenueCents).sum();
    }

    // ---------- marketing ----------
    public String marketingEmail() {
        long gross = order.lines().stream().mapToLong(l -> l.qty() * l.priceCents()).sum();
        long paid = order.lines().stream().mapToLong(this::netAmount).sum();
        return "Você pagou " + brl(paid) + " e economizou " + brl(gross - paid) + " com o cupom.";
    }

    // ---------- persistência e envio ----------
    public void process() {
        db.insert("orders", Map.of("id", order.id(), "total_cents", revenueCents()));
        db.insert("invoices", Map.of("order_id", order.id(), "text", invoice()));
        mail.send(order.email(), "Seu pedido " + order.id(), marketingEmail());
    }
}
