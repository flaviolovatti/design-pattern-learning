package designpatterns.principles.lsp.before;

import designpatterns.principles.lsp.before.Cart.Line;

import java.util.ArrayList;
import java.util.List;

/** A expedição também chama weightGrams(), e também precisou do seu instanceof (o 4º). */
public final class ShippingLabels {

    private ShippingLabels() {
    }

    public static List<String> labels(List<Line> lines) {
        List<String> out = new ArrayList<>();
        for (Line l : lines) {
            if (l.product() instanceof DigitalProduct) {                  // instanceof 4
                continue;
            }
            out.add(l.qty() + "× " + l.product().name() + " · " + l.product().weightGrams() * l.qty() + " g");
        }
        return out;
    }
}
