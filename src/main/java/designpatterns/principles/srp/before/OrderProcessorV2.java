package designpatterns.principles.srp.before;

import designpatterns.principles.srp.Database;
import designpatterns.principles.srp.MailServer;
import designpatterns.principles.srp.Sample.RawLine;
import designpatterns.principles.srp.Sample.RawOrder;

/**
 * O mesmo OrderProcessor depois do ticket FISCAL-482 ("o cupom é desconto condicionado e não reduz a base do ICMS;
 * arredonde o imposto por item"). Na vida real é o mesmo arquivo editado; aqui fica ao lado para a demo comparar.
 * Quem fez o ticket mudou o helper que parecia ser "do imposto", e não viu que a receita e o e-mail usam o mesmo helper.
 */
public class OrderProcessorV2 extends OrderProcessor {

    public OrderProcessorV2(RawOrder order, Database db, MailServer mail) {
        super(order, db, mail);
    }

    /** FISCAL-482: a base do imposto ignora o cupom. */
    @Override
    protected long netAmount(RawLine l) {
        return l.qty() * l.priceCents();
    }

    /** FISCAL-482: arredonda por item e soma. */
    @Override
    public long taxCents() {
        return order.lines().stream().mapToLong(l -> (netAmount(l) * 18 + 50) / 100).sum();
    }
}
