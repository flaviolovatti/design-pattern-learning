package designpatterns.architecture.datamapper;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.datamapper.after.PricingChecks;
import designpatterns.architecture.datamapper.after.ProductMapper;
import designpatterns.architecture.datamapper.after.ProductMapperV1;
import designpatterns.architecture.datamapper.before.Product;
import designpatterns.architecture.datamapper.modern.Catalog;
import designpatterns.architecture.datamapper.modern.Catalog.Digital;
import designpatterns.architecture.datamapper.modern.Catalog.Money;
import designpatterns.architecture.datamapper.modern.Catalog.Physical;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo do Data Mapper com o catálogo de produtos em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/27-data-mapper.html.
 */
public class DataMapperDemo {

    /** O preço de venda certo de cada produto, calculado à mão a partir dos dados do Seed. */
    private static final Map<String, Long> EXPECTED = Map.of("P-1", 35_910L, "P-2", 10_450L, "P-3", 5_990L, "P-4", 19_920L);

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_activeRecord();
        scenario2_migration();
        scenario3_dataMapper();
        scenario4_modern();
    }

    static void scenario1_activeRecord() {
        title("Cenário 1 — Antes: Active Record, o produto é a linha da tabela");
        Database db = Seed.catalog();
        section("Catálogo");
        for (Product p : Product.all(db)) {
            say("%-4s %-20s %-9s venda %-10s %s", p.id(), p.name(), p.kind(), brl(p.salePriceCents()), p.isAvailable() ? "disponível" : "esgotado");
        }
        say("💥 Os dois produtos digitais aparecem esgotados: stock é nulo na tabela, e o Active Record só conhece a linha.");
        say("   O objeto tem estoque, peso e link de download, sirvam ou não para o tipo de produto.");

        section("Testando a regra de preço");
        var report = designpatterns.architecture.datamapper.before.PricingChecks.run();
        report.checks().forEach(c -> say("%s %s", c.ok() ? "✓" : "✗", c.name()));
        say("💥 %d idas ao banco para testar uma conta: não existe Product sem linha.", report.queries());
        say("💥 E o teste do e-book falha: o defeito não está na conta, está no formato do objeto, que é o da tabela.");
    }

    static void scenario2_migration() {
        title("Cenário 2 — Antes: a migração de esquema chega na regra de preço");
        Database db = Seed.catalog();
        Seed.migrate(db);
        say("%s", db.log().get(0));
        say("colunas agora: %s", db.columns("products"));

        section("O mesmo catálogo, sem nenhum erro");
        int wrong = 0;
        for (Product p : Product.all(db)) {
            long expected = EXPECTED.get(p.id());
            boolean ok = p.salePriceCents() == expected;
            if (!ok) {
                wrong++;
            }
            say("%-4s %-20s venda %-10s %s", p.id(), p.name(), brl(p.salePriceCents()), ok ? "" : "💥 deveria ser " + brl(expected));
        }
        say("💥 %d de 4 preços errados: getOrDefault(\"price\", 0) leu zero, e o piso da margem virou o preço.", wrong);
        say("   O mouse escapou por sorte: o piso já era o preço dele.");

        section("E o save() ainda escreve o esquema velho");
        db.resetStats();
        Product keyboard = Product.find(db, "P-1");
        keyboard.setPromoPct(20);
        keyboard.save();
        say("%s", db.log().get(1));
        say("💥 A coluna price voltou, com 0.0. Para consertar, é preciso abrir Product.java, a classe com a regra de preço.");
    }

    static void scenario3_dataMapper() {
        title("Cenário 3 — Depois: domínio sem banco e um ProductMapper");
        section("A regra testada com new");
        List<PricingChecks.Check> checks = PricingChecks.run();
        checks.forEach(c -> say("%s %s", c.ok() ? "✓" : "✗", c.name()));
        say("%d verificações, 0 idas ao banco.", checks.size());

        section("Catálogo pelo mapper (esquema v1)");
        Database db = Seed.catalog();
        ProductMapper v1 = new ProductMapperV1(db);
        printAfter(v1.findAll());
        say("Físico e digital são classes diferentes; o mapper decide qual criar pela coluna kind.");

        section("A mesma migração");
        Seed.migrate(db);
        try {
            v1.findAll();
        } catch (NullPointerException e) {
            say("ProductMapperV1.findAll() → NullPointerException: a coluna price não existe mais");
        }
        say("A falha é alta e fica na borda, no primeiro teste do mapper. Muda-se readPrice e writePrice:");
        ProductMapper v2 = new ProductMapper(db);
        printAfter(v2.findAll());

        section("Mudar a promoção e gravar");
        db.resetStats();
        var keyboard = v2.find("P-1").orElseThrow();
        keyboard.changePromo(20);
        v2.update(keyboard);
        say("%s", db.log().get(1));
        say("P-1 relido → venda %s", brl(v2.find("P-1").orElseThrow().salePriceCents()));
        say("Arquivos que a migração tocou: ProductMapper.java (2 métodos).");
        say("Product, PhysicalProduct, DigitalProduct e PricingChecks: intactos.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: records selados e o mapeamento como funções");
        Database db = Seed.catalog();
        Seed.migrate(db);
        Catalog.Table<Catalog.Product> products = new Catalog.Table<>(db, Catalog.PRODUCTS);

        section("Tabela única, tipos separados");
        for (Catalog.Product p : products.findAll()) {
            String detail = switch (p) {
                case Physical ph -> "estoque " + ph.stock() + ", " + ph.weightGrams() + " g";
                case Digital d -> d.downloadUrl();
            };
            say("%-4s %-20s venda %-10s %-11s %s", p.id(), p.name(), brl(p.salePrice().cents()),
                    Catalog.available(p) ? "disponível" : "esgotado", detail);
        }

        section("Ida e volta");
        db.resetStats();
        products.insert(new Digital("P-6", "Planilha de custos", new Money(1_990, "BRL"), new Money(0, "BRL"), 0, "https://loja/dl/planilha"));
        var back = products.find("P-6").orElseThrow();
        say("%s", db.log().get(0));
        say("find(\"P-6\") → %s %s, venda %s, %s", back.getClass().getSimpleName(), back.id(), brl(back.salePrice().cents()),
                ((Digital) back).downloadUrl());
        say("igual ao original? %s (records comparam por valor)", back.equals(new Digital("P-6", "Planilha de custos",
                new Money(1_990, "BRL"), new Money(0, "BRL"), 0, "https://loja/dl/planilha")));

        section("Um kind que o código não conhece");
        Seed.insertGiftCard(db);
        try {
            products.findAll();
        } catch (IllegalStateException e) {
            say("findAll() → %s", e.getMessage());
        }
        say("No Active Record, o vale-presente entraria como um produto qualquer, \"esgotado\" e sem erro.");
        say("Aqui a leitura recusa na borda. E na escrita, o switch sobre o sealed não tem default:");
        say("um GiftCard novo em permits não compila até o mapper saber gravá-lo.");
    }

    private static void printAfter(List<designpatterns.architecture.datamapper.after.Product> all) {
        for (var p : all) {
            say("%-4s %-20s %-15s venda %-10s %s", p.id(), p.name(), p.getClass().getSimpleName(), brl(p.salePriceCents()),
                    p.isAvailable() ? "disponível" : "esgotado");
        }
    }
}
