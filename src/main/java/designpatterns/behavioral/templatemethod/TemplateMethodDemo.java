package designpatterns.behavioral.templatemethod;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.templatemethod.after.FeedImporter;
import designpatterns.behavioral.templatemethod.after.FixedWidthImporter;
import designpatterns.behavioral.templatemethod.after.ReviewedJsonImporter;
import designpatterns.behavioral.templatemethod.before.CsvImporter;
import designpatterns.behavioral.templatemethod.before.JsonLinesImporter;
import designpatterns.behavioral.templatemethod.modern.FeedFormat;
import designpatterns.behavioral.templatemethod.modern.Imports;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Demo do Template Method com importação de catálogo de fornecedores em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/17-template-method.html.
 */
public class TemplateMethodDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_hooks();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o mesmo algoritmo copiado em cada importador");
        say("O CsvImporter recebeu as correções de março (preço ≤ 0), abril (espaços) e maio (duplicados).");
        say("O JsonLinesImporter foi copiado dele em fevereiro, antes de todas elas.");

        section("Fornecedor A, CSV: o importador corrigido");
        Catalog a = new Catalog();
        print(new CsvImporter().importFeed(Feeds.SUPPLIER_A_CSV, a), a);

        section("Fornecedor B, JSON Lines: a cópia antiga");
        Catalog b = new Catalog();
        print(new JsonLinesImporter().importFeed(Feeds.SUPPLIER_B_JSONL, b), b);
        say("💥 B-201 foi para a loja por %s, B-200 aparece %d vezes e b-202 entrou com espaços e em minúsculas.",
                brl(0), b.count("B-200"));
        say("   As regras eram as mesmas; o código que as aplica é que eram dois.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: o algoritmo na base (final), o formato na subclasse");
        Catalog a = new Catalog();
        print(new designpatterns.behavioral.templatemethod.after.CsvImporter().importFeed(Feeds.SUPPLIER_A_CSV, a), a);
        Catalog b = new Catalog();
        print(new designpatterns.behavioral.templatemethod.after.JsonLinesImporter().importFeed(Feeds.SUPPLIER_B_JSONL, b), b);
        say("Mesmo arquivo do cenário 1: agora o JSON recusa o preço zero e o duplicado, e normaliza a webcam.");

        section("Requisito novo: Fornecedor C manda arquivo posicional");
        say("FixedWidthImporter.java: parse() com três substring() e skip() para HEADER e TRAILER.");
        Catalog c = new Catalog();
        FeedImporter fixed = new FixedWidthImporter();
        print(fixed.importFeed(Feeds.SUPPLIER_C_FIXED, c), c);
        say("Arquivos alterados: 0. Validação escrita no arquivo novo: 0 linhas. Esquecê-la não é possível.");
    }

    static void scenario3_hooks() {
        title("Cenário 3 — Ganchos: o que a subclasse pode mudar, e o que não pode");
        say("Compras pediu revisão manual de tudo acima de %s no Fornecedor B, com aviso por e-mail.",
                brl(ReviewedJsonImporter.REVIEW_ABOVE_CENTS));
        say("ReviewedJsonImporter sobrescreve dois ganchos: extraCheck() e afterImport().");
        ReviewedJsonImporter reviewed = new ReviewedJsonImporter();
        Catalog b = new Catalog();
        print(reviewed.importFeed(Feeds.SUPPLIER_B_JSONL, b), b);
        reviewed.outbox().forEach(m -> say("✉ %s", m));

        section("O que a subclasse não consegue fazer");
        say("importFeed() é final: sobrescrever para pular a validação não compila.");
        say("normalize() e validate() são private: nem aparecem para a subclasse.");
        say("A base chama os ganchos na ordem dela (princípio de Hollywood): skip → parse → normalize");
        say("→ validate → extraCheck → deduplica → grava → afterImport.");

        section("O custo da herança");
        say("Se o Fornecedor A (CSV) pedir a mesma revisão: ReviewedCsvImporter, repetindo os dois ganchos.");
        say("Formatos × regras extras = uma subclasse por combinação. O cenário 4 troca herança por composição.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: o template recebe funções (como o JdbcTemplate)");
        Predicate<Product> expensive = p -> p.priceCents() > 500_000;
        String reason = "acima de R$ 5.000,00, vai para revisão manual";
        FeedFormat jsonReviewed = FeedFormat.JSON_LINES.rejecting(expensive, reason);
        FeedFormat csvReviewed = FeedFormat.CSV.rejecting(expensive, reason);

        Catalog b = new Catalog();
        print(Imports.run(Feeds.SUPPLIER_B_JSONL, b, jsonReviewed), b);
        Catalog a = new Catalog();
        print(Imports.run(Feeds.SUPPLIER_A_CSV, a, csvReviewed), a);
        say("A mesma regra em dois formatos, sem classe nova: o monitor de R$ 7.499,00 do CSV também ficou retido.");
        say("rejecting() devolve um formato com uma regra a mais; o FeedFormat.CSV original não muda.");

        section("Fornecedor D manda TSV: um formato declarado no lugar, em três linhas");
        FeedFormat tsv = FeedFormat.of("TSV", line -> line.startsWith("sku\t"), line -> {
            String[] f = line.split("\t", -1);
            return new Product(f[0], f[1], Prices.decimalToCents(f[2]));
        });
        Feed d = new Feed("Fornecedor D (TSV)", "sku\tnome\tpreco\nD-400\tPower bank 10.000 mAh\t119,90\nD-401\tCapa de silicone\t0\n");
        Catalog cd = new Catalog();
        print(Imports.run(d, cd, tsv), cd);
        say("Bom para variações pequenas e combináveis. Quando o formato tem estado e muita lógica");
        say("(conexão SFTP, paginação de API), uma classe com nome continua mais fácil de testar e de achar.");
    }

    private static void print(ImportReport r, Catalog catalog) {
        say("%s: %d lidas, %d importadas, %d recusadas", r.supplier(), r.read(), r.imported(), r.rejected().size());
        for (Product p : catalog.rows()) say("  ✓ %-6s %-24s %12s", p.sku(), "\"" + p.name() + "\"", brl(p.priceCents()));
        for (String why : r.rejected()) say("  ✗ %s", why);
    }
}
