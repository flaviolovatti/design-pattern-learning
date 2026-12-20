package designpatterns.behavioral.templatemethod.after;

import designpatterns.behavioral.templatemethod.Prices;
import designpatterns.behavioral.templatemethod.Product;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JSON Lines, um objeto por linha. Só o parse: preço zero, duplicados e espaços agora são tratados
 * pela base, igual ao CSV. Não é {@code final} porque {@link ReviewedJsonImporter} estende esta classe.
 */
public class JsonLinesImporter extends FeedImporter {

    private static final Pattern LINE =
            Pattern.compile("\\{\"sku\":\"([^\"]*)\",\"nome\":\"([^\"]*)\",\"preco\":(-?[0-9.]+)}");

    @Override
    protected Product parse(String line) {
        Matcher m = LINE.matcher(line.trim());
        if (!m.matches()) throw new IllegalArgumentException("JSON fora do formato esperado");
        return new Product(m.group(1), m.group(2), Prices.decimalToCents(m.group(3)));
    }
}
