package designpatterns.behavioral.templatemethod.after;

import designpatterns.behavioral.templatemethod.Product;

/**
 * O requisito novo: o Fornecedor C manda um arquivo posicional de um ERP antigo.
 * Um arquivo novo com o parse e um gancho. A validação, a normalização e a deduplicação vêm de graça,
 * e não há como esquecê-las: elas nem estão aqui.
 */
public final class FixedWidthImporter extends FeedImporter {

    static final int LENGTH = 48;

    @Override
    protected boolean skip(String line) {
        return line.startsWith("HEADER") || line.startsWith("TRAILER");
    }

    @Override
    protected Product parse(String line) {
        if (line.length() != LENGTH) throw new IllegalArgumentException("esperava " + LENGTH + " colunas, veio " + line.length());
        return new Product(line.substring(0, 8), line.substring(8, 38), Long.parseLong(line.substring(38, 48)));
    }
}
