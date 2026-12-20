package designpatterns.behavioral.templatemethod.modern;

import designpatterns.behavioral.templatemethod.Catalog;
import designpatterns.behavioral.templatemethod.Feed;
import designpatterns.behavioral.templatemethod.ImportReport;
import designpatterns.behavioral.templatemethod.Product;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * MODERNO: o método-template continua existindo, mas recebe as partes variáveis como argumento
 * em vez de chamá-las numa subclasse. É o desenho do {@code JdbcTemplate.query(sql, rowMapper)} do Spring:
 * o template cuida da conexão, do loop e dos erros; você passa só a função que muda.
 *
 * <p>Os ganchos "depois de importar" somem: quem chama recebe o relatório e faz o que quiser com ele.
 * A classe é {@code final} e o construtor é privado: não há o que estender.
 */
public final class Imports {

    private Imports() {
    }

    public static ImportReport run(Feed feed, Catalog catalog, FeedFormat format) {
        List<String> rejected = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int read = 0;
        int imported = 0;
        for (String line : feed.content().lines().toList()) {
            if (line.isBlank() || format.skip().test(line)) continue;
            read++;
            Product p;
            try {
                p = normalize(format.parser().apply(line));
            } catch (RuntimeException e) {
                rejected.add("linha " + read + ": " + e.getMessage());
                continue;
            }
            Optional<String> problem = problem(p, format);
            if (problem.isPresent()) {
                rejected.add(p.sku() + ": " + problem.get());
                continue;
            }
            if (!seen.add(p.sku())) {
                rejected.add(p.sku() + ": duplicado no arquivo");
                continue;
            }
            catalog.save(p);
            imported++;
        }
        return new ImportReport(feed.supplier(), read, imported, rejected);
    }

    private static Product normalize(Product p) {
        return new Product(p.sku().trim().toUpperCase(), p.name().trim().replaceAll("\\s+", " "), p.priceCents());
    }

    private static Optional<String> problem(Product p, FeedFormat format) {
        if (p.sku().isEmpty()) return Optional.of("SKU vazio");
        if (p.name().isEmpty()) return Optional.of("nome vazio");
        if (p.priceCents() <= 0) return Optional.of("preço deve ser maior que zero");
        return format.checks().stream().filter(c -> c.rejects().test(p)).map(FeedFormat.Check::reason).findFirst();
    }
}
