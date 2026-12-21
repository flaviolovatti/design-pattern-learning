package designpatterns.architecture.datamapper.after;

import java.util.ArrayList;
import java.util.List;

/** Os mesmos testes da regra de preço, agora com new: nenhum banco, nenhuma linha, nenhuma consulta. */
public final class PricingChecks {

    private PricingChecks() {
    }

    public record Check(String name, boolean ok) { }

    public static List<Check> run() {
        List<Check> out = new ArrayList<>();
        Product keyboard = new PhysicalProduct("T-1", "Teclado", 39_900, 14_000, 10, 12, 900);
        out.add(new Check("promoção de 10% no teclado: R$ 359,10", keyboard.salePriceCents() == 35_910));
        Product mouse = new PhysicalProduct("T-2", "Mouse", 12_990, 9_500, 30, 0, 120);
        out.add(new Check("margem mínima segura o mouse em R$ 104,50", mouse.salePriceCents() == 10_450));
        Product ebook = new DigitalProduct("T-3", "E-book", 5_990, 500, 0, "https://x");
        out.add(new Check("e-book (digital) está sempre disponível", ebook.isAvailable()));
        out.add(new Check("mouse com estoque 0 está indisponível", !mouse.isAvailable()));
        boolean refused;
        try {
            keyboard.changePromo(95);
            refused = false;
        } catch (IllegalArgumentException e) {
            refused = true;
        }
        out.add(new Check("promoção acima de 90% é recusada", refused));
        return out;
    }
}
