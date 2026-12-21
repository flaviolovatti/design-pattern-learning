package designpatterns.principles.srp.after;

import static designpatterns.common.Console.brl;

/** Do fiscal: o texto da nota. Recebe o cálculo do imposto pronto. */
public final class InvoiceGenerator {

    private final TaxCalculator tax;

    public InvoiceGenerator(TaxCalculator tax) {
        this.tax = tax;
    }

    public long taxCents(Order o) {
        return tax.taxCents(o);
    }

    public String invoice(Order o) {
        return "NF " + o.id() + " · base " + brl(tax.baseCents(o)) + " · ICMS " + brl(tax.taxCents(o));
    }
}
