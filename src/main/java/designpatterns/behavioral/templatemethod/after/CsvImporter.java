package designpatterns.behavioral.templatemethod.after;

import designpatterns.behavioral.templatemethod.Prices;
import designpatterns.behavioral.templatemethod.Product;

/** CSV separado por ponto e vírgula, com cabeçalho e comentários começando com '#'. */
public final class CsvImporter extends FeedImporter {

    @Override
    protected boolean skip(String line) {
        return line.startsWith("sku;") || line.startsWith("#");
    }

    @Override
    protected Product parse(String line) {
        String[] f = line.split(";", -1);
        if (f.length != 3) throw new IllegalArgumentException("esperava 3 colunas, veio " + f.length);
        return new Product(f[0], f[1], Prices.decimalToCents(f[2]));
    }
}
