package designpatterns.architecture.datamapper.before;

import designpatterns.architecture.datamapper.Database;

import java.util.ArrayList;
import java.util.List;

/**
 * Os testes da regra de preço no Active Record: cada um precisa de um banco, de um INSERT e de um SELECT,
 * porque não existe Product sem linha.
 */
public final class PricingChecks {

    private PricingChecks() {
    }

    public record Check(String name, boolean ok) { }

    public record Report(List<Check> checks, int queries) { }

    public static Report run() {
        Database db = new Database();
        List<Check> out = new ArrayList<>();
        Product keyboard = Product.create(db, "T-1", "Teclado", "PHYSICAL", 399.00, 140.00, 10, 12, 900, null);
        out.add(new Check("promoção de 10% no teclado: R$ 359,10", keyboard.salePriceCents() == 35_910));
        Product mouse = Product.create(db, "T-2", "Mouse", "PHYSICAL", 129.90, 95.00, 30, 0, 120, null);
        out.add(new Check("margem mínima segura o mouse em R$ 104,50", mouse.salePriceCents() == 10_450));
        Product ebook = Product.create(db, "T-3", "E-book", "DIGITAL", 59.90, 5.00, 0, null, null, "https://x");
        out.add(new Check("e-book (digital) está sempre disponível", ebook.isAvailable()));
        out.add(new Check("mouse com estoque 0 está indisponível", !mouse.isAvailable()));
        return new Report(out, db.queries());
    }
}
