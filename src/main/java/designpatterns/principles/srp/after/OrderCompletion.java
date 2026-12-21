package designpatterns.principles.srp.after;

import designpatterns.principles.srp.MailServer;

/**
 * A fachada fina que fecha o pedido: chama cada responsável na ordem certa.
 * Não tem regra própria; quem quiser saber o imposto, a receita ou o texto do e-mail olha na classe do ator.
 */
public final class OrderCompletion {

    private final OrderStore store;
    private final InvoiceGenerator invoices;
    private final MarketingEmail emails;
    private final MailServer mail;

    public OrderCompletion(OrderStore store, InvoiceGenerator invoices, MarketingEmail emails, MailServer mail) {
        this.store = store;
        this.invoices = invoices;
        this.emails = emails;
        this.mail = mail;
    }

    public void complete(Order o) {
        store.save(o, invoices.invoice(o));
        mail.send(o.email(), emails.subject(o), emails.body(o));
    }
}
