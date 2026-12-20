package designpatterns.behavioral.templatemethod.modern;

import designpatterns.behavioral.templatemethod.Prices;
import designpatterns.behavioral.templatemethod.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MODERNO: o que variava entre as subclasses vira dado. Um formato é um record com funções:
 * quais linhas pular, como interpretar uma linha e quais regras extras aplicar.
 *
 * <p>As regras extras se compõem com {@link #rejecting}: a revisão manual acima de R$ 5.000,00 vale para
 * qualquer formato sem nenhuma classe nova. Com herança, cada combinação formato × regra era uma subclasse.
 */
public record FeedFormat(String name, Predicate<String> skip, Function<String, Product> parser, List<Check> checks) {

    /** Uma regra extra: se {@code rejects} for verdadeiro, a linha é recusada com {@code reason}. */
    public record Check(Predicate<Product> rejects, String reason) {
    }

    public FeedFormat {
        checks = List.copyOf(checks);
    }

    public static FeedFormat of(String name, Predicate<String> skip, Function<String, Product> parser) {
        return new FeedFormat(name, skip, parser, List.of());
    }

    /** Devolve um formato novo com uma regra a mais. O original não muda. */
    public FeedFormat rejecting(Predicate<Product> when, String reason) {
        List<Check> more = new ArrayList<>(checks);
        more.add(new Check(when, reason));
        return new FeedFormat(name, skip, parser, more);
    }

    public static final FeedFormat CSV = of("CSV",
            line -> line.startsWith("sku;") || line.startsWith("#"),
            line -> {
                String[] f = line.split(";", -1);
                if (f.length != 3) throw new IllegalArgumentException("esperava 3 colunas, veio " + f.length);
                return new Product(f[0], f[1], Prices.decimalToCents(f[2]));
            });

    private static final Pattern JSON_LINE =
            Pattern.compile("\\{\"sku\":\"([^\"]*)\",\"nome\":\"([^\"]*)\",\"preco\":(-?[0-9.]+)}");

    public static final FeedFormat JSON_LINES = of("JSON Lines",
            line -> false,
            line -> {
                Matcher m = JSON_LINE.matcher(line.trim());
                if (!m.matches()) throw new IllegalArgumentException("JSON fora do formato esperado");
                return new Product(m.group(1), m.group(2), Prices.decimalToCents(m.group(3)));
            });

    public static final FeedFormat FIXED_WIDTH = of("posicional",
            line -> line.startsWith("HEADER") || line.startsWith("TRAILER"),
            line -> {
                if (line.length() != 48) throw new IllegalArgumentException("esperava 48 colunas, veio " + line.length());
                return new Product(line.substring(0, 8), line.substring(8, 38), Long.parseLong(line.substring(38, 48)));
            });
}
