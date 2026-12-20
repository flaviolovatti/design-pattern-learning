package designpatterns.behavioral.templatemethod.after;

import static designpatterns.common.Console.brl;

import designpatterns.behavioral.templatemethod.ImportReport;
import designpatterns.behavioral.templatemethod.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ganchos em ação: o Fornecedor B teve um preço de R$ 12.999,00 digitado como R$ 129,99 no mês passado,
 * e compras pediu revisão manual de tudo acima de R$ 5.000,00, com aviso por e-mail.
 *
 * <p>Repare no custo da herança: se o Fornecedor A (CSV) pedir a mesma regra, a saída é uma
 * {@code ReviewedCsvImporter} repetindo estes dois métodos. Ganchos por herança não se combinam;
 * o pacote {@code modern} resolve isso com composição.
 */
public final class ReviewedJsonImporter extends JsonLinesImporter {

    public static final long REVIEW_ABOVE_CENTS = 500_000;

    private final List<String> outbox = new ArrayList<>();

    @Override
    protected Optional<String> extraCheck(Product p) {
        return p.priceCents() > REVIEW_ABOVE_CENTS
                ? Optional.of("acima de " + brl(REVIEW_ABOVE_CENTS) + ", vai para revisão manual")
                : Optional.empty();
    }

    @Override
    protected void afterImport(ImportReport report) {
        long held = report.rejected().stream().filter(r -> r.contains("revisão manual")).count();
        if (held > 0) outbox.add("para compras@loja: " + held + " item(ns) de " + report.supplier() + " aguardando revisão");
    }

    public List<String> outbox() {
        return List.copyOf(outbox);
    }
}
