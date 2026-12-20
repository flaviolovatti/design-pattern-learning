package designpatterns.behavioral.templatemethod.after;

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
 * DEPOIS: a classe abstrata com o método-template.
 *
 * <p>{@link #importFeed} é o algoritmo, escrito uma vez e marcado {@code final}: nenhuma subclasse consegue
 * pular a validação ou mudar a ordem dos passos. As subclasses preenchem só o que varia:
 * <ul>
 *   <li>{@link #parse}: passo abstrato, obrigatório. É a única coisa que um formato novo precisa escrever.</li>
 *   <li>{@link #skip}, {@link #extraCheck}, {@link #afterImport}: ganchos (hooks) com implementação padrão
 *       que não faz nada. A subclasse sobrescreve se quiser.</li>
 * </ul>
 * Normalizar, validar e deduplicar são privados: são regra da empresa, não do formato.
 *
 * <p>É o "princípio de Hollywood": não nos chame, nós chamamos você. A subclasse não chama a base;
 * a base chama a subclasse nos pontos que ela mesma definiu.
 */
public abstract class FeedImporter {

    /** O método-template. {@code final} é o que transforma "convenção" em garantia. */
    public final ImportReport importFeed(Feed feed, Catalog catalog) {
        List<String> rejected = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int read = 0;
        int imported = 0;
        for (String line : feed.content().lines().toList()) {
            if (line.isBlank() || skip(line)) continue;                              // gancho
            read++;
            Product parsed;
            try {
                parsed = normalize(parse(line));                                     // abstrato → fixo
            } catch (RuntimeException e) {
                rejected.add("linha " + read + ": " + e.getMessage());
                continue;
            }
            Product p = parsed;
            Optional<String> problem = validate(p).or(() -> extraCheck(p));        // fixo → gancho
            if (problem.isPresent()) {
                rejected.add(p.sku() + ": " + problem.get());
                continue;
            }
            if (!seen.add(p.sku())) {                                                // fixo
                rejected.add(p.sku() + ": duplicado no arquivo");
                continue;
            }
            catalog.save(p);
            imported++;
        }
        ImportReport report = new ImportReport(feed.supplier(), read, imported, rejected);
        afterImport(report);                                                         // gancho
        return report;
    }

    /** Passo abstrato: transforma uma linha do arquivo em produto, ainda sem normalizar. Lance exceção se não der. */
    protected abstract Product parse(String line);

    /** Gancho: linhas que não são dados (cabeçalho, comentário, trailer). Por padrão, nenhuma. */
    protected boolean skip(String line) {
        return false;
    }

    /** Gancho: regra extra de um fornecedor específico, depois da validação comum. Por padrão, nenhuma. */
    protected Optional<String> extraCheck(Product p) {
        return Optional.empty();
    }

    /** Gancho: o que fazer com o relatório (avisar alguém, publicar evento). Por padrão, nada. */
    protected void afterImport(ImportReport report) {
    }

    private static Product normalize(Product p) {
        return new Product(p.sku().trim().toUpperCase(), p.name().trim().replaceAll("\\s+", " "), p.priceCents());
    }

    private static Optional<String> validate(Product p) {
        if (p.sku().isEmpty()) return Optional.of("SKU vazio");
        if (p.name().isEmpty()) return Optional.of("nome vazio");
        if (p.priceCents() <= 0) return Optional.of("preço deve ser maior que zero");
        return Optional.empty();
    }
}
