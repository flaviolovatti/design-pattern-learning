package designpatterns.idioms.valueobject;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.idioms.valueobject.after.Cep;
import designpatterns.idioms.valueobject.after.Checkout;
import designpatterns.idioms.valueobject.after.FreightService;
import designpatterns.idioms.valueobject.after.Item;
import designpatterns.idioms.valueobject.after.Money;
import designpatterns.idioms.valueobject.after.Quantity;
import designpatterns.idioms.valueobject.before.SupplierImport;
import designpatterns.idioms.valueobject.modern.Order;
import designpatterns.idioms.valueobject.modern.Values;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Demo do Value Object com dinheiro, CEP e quantidade no checkout, em 4 cenários.
 * Acompanhe a saída junto com docs/idioms/38-value-object.html.
 */
public class ValueObjectDemo {

    static final BigDecimal RATE = new BigDecimal(Sample.USD_BRL);

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_primitives();
        scenario2_cents();
        scenario3_after();
        scenario4_modern();
    }

    static void scenario1_primitives() {
        title("Cenário 1 — Antes: o carrinho feito de long, String e int");
        var b = new Object() {
            final designpatterns.idioms.valueobject.before.Item teclado =
                    new designpatterns.idioms.valueobject.before.Item("SKU-TEC", 12_990, 7_990, "BRL", 1);
            final designpatterns.idioms.valueobject.before.Item mouse =
                    new designpatterns.idioms.valueobject.before.Item("SKU-MOU", 4_990, 2_600, "BRL", 2);
            final designpatterns.idioms.valueobject.before.Item adaptador =
                    new designpatterns.idioms.valueobject.before.Item("SKU-ADP", 1_990, 1_100, "USD", 1);
        };

        section("Um item importado, cotado em dólar");
        long charged = designpatterns.idioms.valueobject.before.Checkout.totalCents(List.of(b.teclado, b.mouse, b.adaptador));
        long real = 12_990 + 9_980 + new BigDecimal(1_990).multiply(RATE).longValue();
        say("teclado R$ 129,90 · 2 mouses R$ 49,90 · adaptador US$ 19,90 (dólar a %s)", Sample.USD_BRL.replace('.', ','));
        say("total cobrado: %s", brl(charged));
        say("total real:    %s", brl(real));
        say("💥 US$ 19,90 entrou como R$ 19,90: a loja cobrou %s a menos, e nada reclamou.", brl(real - charged));

        section("O mesmo CEP, vindo do app, do site e do atendimento");
        FreightApi api = new FreightApi();
        var freight = new designpatterns.idioms.valueobject.before.FreightService(api, Sample.BLOCKED_CEPS);
        int passed = 0;
        for (String cep : Sample.CEP_INPUTS) {
            boolean blocked = freight.isBlocked(cep);
            freight.quoteCents(cep);
            if (!blocked) {
                passed++;
            }
            say("%-14s → %s", "\"" + cep + "\"", blocked ? "bloqueado" : "💥 liberado");
        }
        say("💥 %d de 3 pedidos passaram pelo bloqueio do antifraude: a lista guarda \"01310-100\" com hífen.", passed);
        say("💥 %d cotações na transportadora (%d ms) para o mesmo endereço: o cache compara texto.",
                api.calls(), api.calls() * FreightApi.LATENCY_MS);

        section("Quantidade é um int qualquer");
        var negative = new designpatterns.idioms.valueobject.before.Item("SKU-MOU", 4_990, 2_600, "BRL", -2);
        long total = designpatterns.idioms.valueobject.before.Checkout.totalCents(List.of(b.teclado, negative));
        say("teclado ×1 + mouse ×(−2), vindo de uma chamada da API sem validação");
        say("💥 total: %s por um teclado de R$ 129,90, e o estoque \"recebe\" 2 mouses.", brl(total));
    }

    static void scenario2_cents() {
        title("Cenário 2 — Antes: os centavos que somem e aparecem");
        section("O arquivo do fornecedor, lido como double");
        int lost = 0;
        for (Sample.SupplierLine l : Sample.SUPPLIER_FILE) {
            long cents = SupplierImport.toCents(l.reais());
            long exact = new BigDecimal(l.reais()).movePointRight(2).longValueExact();
            boolean wrong = cents != exact;
            if (wrong) {
                lost++;
            }
            say("%-12s %-8s → %5d centavos%s", l.sku(), "\"" + l.reais() + "\"", cents, wrong ? "   💥 deveria ser " + exact : "");
        }
        say("💥 %d de %d preços com 1 centavo a menos. Com %d unidades de cada por mês: %s que a loja não cobra.",
                lost, Sample.SUPPLIER_FILE.size(), Sample.MONTHLY_UNITS, brl((long) lost * Sample.MONTHLY_UNITS));

        section("O cupom de R$ 10,00 rateado entre 3 itens, para a nota fiscal");
        long[] equal = designpatterns.idioms.valueobject.before.Checkout.splitEqually(Sample.COUPON_CENTS, 3);
        say("em partes iguais:   %s → soma %s", fmt(equal), brl(Arrays.stream(equal).sum()));
        long[] lines = {12_990, 4_990, 1_990};
        long[] byValue = designpatterns.idioms.valueobject.before.Checkout.splitByValue(Sample.COUPON_CENTS, lines);
        say("pelo valor do item: %s → soma %s", fmt(byValue), brl(Arrays.stream(byValue).sum()));
        say("💥 A nota soma %s de desconto e o cupom diz R$ 10,00: o fiscal recusa a nota, ou alguém \"acerta\" à mão.",
                brl(Arrays.stream(byValue).sum()));

        section("Preço e custo: dois long seguidos");
        var swapped = new designpatterns.idioms.valueobject.before.Item("SKU-TEC", 7_990, 12_990, "BRL", 1);
        say("new Item(\"SKU-TEC\", 7_990, 12_990, ...)   // quem chamou passou (custo, preço)");
        say("💥 compila e roda: o teclado sai por %s, com margem de %s.", brl(swapped.priceCents), brl(swapped.marginCents()));
    }

    static void scenario3_after() {
        title("Cenário 3 — Depois: Money, Cep e Quantity como objetos de valor");
        Item teclado = new Item("SKU-TEC", Money.brl(12_990), Money.brl(7_990), Quantity.of(1));
        Item mouse = new Item("SKU-MOU", Money.brl(4_990), Money.brl(2_600), Quantity.of(2));
        Item adaptador = new Item("SKU-ADP", Money.of(1_990, "USD"), Money.of(1_100, "USD"), Quantity.of(1));
        List<Item> cart = List.of(teclado, mouse, adaptador);

        section("Moeda");
        try {
            Checkout.total(cart);
        } catch (IllegalArgumentException e) {
            say("Checkout.total(carrinho)        → recusado: %s", e.getMessage());
        }
        say("Checkout.totalInBrl(carrinho)   → %s (US$ 19,90 × %s = %s)", Checkout.totalInBrl(cart, RATE),
                Sample.USD_BRL.replace('.', ','), adaptador.line().convertTo("BRL", RATE));

        section("CEP");
        FreightApi api = new FreightApi();
        FreightService freight = new FreightService(api, Sample.BLOCKED_CEPS);
        Set<Cep> distinct = new HashSet<>();
        for (String raw : Sample.CEP_INPUTS) {
            Cep cep = Cep.parse(raw);
            distinct.add(cep);
            freight.quote(cep);
            say("%-14s → %s, %s", "\"" + raw + "\"", cep, freight.isBlocked(cep) ? "bloqueado" : "liberado");
        }
        say("3 entradas, %d CEP, %d cotação (%d ms), 3 de 3 bloqueados.", distinct.size(), api.calls(),
                api.calls() * FreightApi.LATENCY_MS);
        for (String raw : Sample.INVALID_CEPS) {
            try {
                Cep.parse(raw);
            } catch (IllegalArgumentException e) {
                say("Cep.parse(\"%s\") → %s", raw, e.getMessage());
            }
        }

        section("Quantidade");
        try {
            Quantity.of(-2);
        } catch (IllegalArgumentException e) {
            say("Quantity.of(-2) → %s", e.getMessage());
        }

        section("Centavos");
        int wrong = 0;
        for (Sample.SupplierLine l : Sample.SUPPLIER_FILE) {
            Money m = Money.parse(l.reais(), "BRL");
            if (m.cents() != new BigDecimal(l.reais()).movePointRight(2).longValueExact()) {
                wrong++;
            }
        }
        say("Money.parse nos %d preços do fornecedor: %d errados (BigDecimal, nunca double).", Sample.SUPPLIER_FILE.size(), wrong);
        Money coupon = Money.brl(Sample.COUPON_CENTS);
        Money[] equal = coupon.split(3);
        Money[] byValue = coupon.allocate(12_990, 4_990, 1_990);
        say("R$ 10,00 em 3 partes:   %s → soma %s", Arrays.toString(equal), sum(equal));
        say("pelo valor do item:     %s → soma %s", Arrays.toString(byValue), sum(byValue));
        say("Os centavos que sobram do piso vão para as maiores frações: nada se perde, nada se cria.");

        section("Igualdade por valor");
        Money a = Money.brl(1_000);
        Money b = Money.parse("10.00", "BRL");
        say("Money.brl(1000).equals(Money.parse(\"10.00\", \"BRL\")) → %s   (a == b → %s)", a.equals(b), a == b);
        say("num HashSet, os dois contam como %d; como chave de Map, valem a mesma entrada.", new HashSet<>(List.of(a, b)).size());

        section("O que o tipo não pega");
        Item swapped = new Item("SKU-TEC", Money.brl(7_990), Money.brl(12_990), Quantity.of(1));
        say("new Item(\"SKU-TEC\", custo, preço, qtd)   // dois Money seguidos");
        say("💥 ainda compila: o teclado sai por %s, margem %s. Money não distingue preço de custo.",
                swapped.price(), swapped.margin());
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: records, um tipo por linha e o contraste com entidade");
        Values.Item teclado = new Values.Item("SKU-TEC", Values.Money.brl(12_990),
                new Values.Cost(Values.Money.brl(7_990)), new Values.Quantity(1));
        Values.Item mouse = new Values.Item("SKU-MOU", Values.Money.brl(4_990),
                new Values.Cost(Values.Money.brl(2_600)), new Values.Quantity(2));
        Values.Item adaptador = new Values.Item("SKU-ADP", Values.Money.of(1_990, "USD"),
                new Values.Cost(Values.Money.of(1_100, "USD")), new Values.Quantity(1));
        List<Values.Item> cart = List.of(teclado, mouse, adaptador);

        section("Os mesmos resultados");
        say("totalInBrl(carrinho)  → %s", Values.totalInBrl(cart, RATE));
        Set<Values.Cep> ceps = Sample.CEP_INPUTS.stream().map(Values.Cep::parse).collect(Collectors.toSet());
        say("as 3 formas do CEP    → %d CEP: %s", ceps.size(), ceps.iterator().next());
        say("R$ 10,00 pelo valor   → %s", Values.Money.brl(Sample.COUPON_CENTS).allocate(12_990, 4_990, 1_990));
        try {
            new Values.Quantity(-2);
        } catch (IllegalArgumentException e) {
            say("new Quantity(-2)      → %s", e.getMessage());
        }

        section("Preço e custo com tipos diferentes");
        String components = Arrays.stream(Values.Item.class.getRecordComponents())
                .map(c -> c.getType().getSimpleName() + " " + c.getName()).collect(Collectors.joining(", "));
        say("record Item(%s)", components);
        say("record Cost(Money value) é uma linha. Passar (custo, preço) no lugar de (preço, custo) não compila:");
        say("\"incompatible types: Cost cannot be converted to Money\". Para errar, alguém precisa escrever new Cost(preço).");
        say("teclado: preço %s, margem %s", teclado.price(), teclado.margin());

        section("Quanto código custa cada versão");
        long classic = lines("after/Money.java") + lines("after/Cep.java") + lines("after/Quantity.java");
        long records = lines("modern/Values.java");
        if (classic > 0 && records > 0) {
            say("clássico: Money + Cep + Quantity em %d linhas, %d delas só de equals, hashCode e toString", classic,
                    boilerplate());
            say("records:  Money + Cep + Quantity + Cost + Item + totalInBrl em %d linhas", records);
        } else {
            say("(rode a partir da raiz do projeto para contar as linhas dos arquivos-fonte)");
        }

        section("Valor × entidade");
        Order p1 = new Order("P-1").add(teclado);
        Order p2 = new Order("P-2").add(teclado);
        Order p1again = new Order("P-1").add(mouse);
        say("Money.brl(12990).equals(Money.brl(12990))     → %s   (valor: o conteúdo é a identidade)",
                Values.Money.brl(12_990).equals(Values.Money.brl(12_990)));
        say("P-1 e P-2 com o mesmo teclado: iguais?       → %s  (entidade: o id é a identidade)", p1.equals(p2));
        say("P-1 de novo, agora com um mouse: o mesmo?    → %s   (o pedido mudou, continua sendo o P-1)", p1.equals(p1again));
        say("Um DTO (31) também é um record de dados, mas existe para atravessar a fronteira, não para ter regras.");
        say("O Valhalla (value classes, JEP 401) promete objetos de valor sem custo de alocação; o código acima não muda.");
    }

    private static String fmt(long[] cents) {
        return Arrays.stream(cents).mapToObj(c -> brl(c)).collect(Collectors.joining(", ", "[", "]"));
    }

    private static Money sum(Money[] parts) {
        Money total = Money.brl(0);
        for (Money m : parts) {
            total = total.plus(m);
        }
        return total;
    }

    private static final Path SRC = Path.of("src/main/java/designpatterns/idioms/valueobject");

    private static long lines(String file) {
        try {
            return Files.readAllLines(SRC.resolve(file)).stream().filter(l -> !l.isBlank()).count();
        } catch (IOException e) {
            return 0;
        }
    }

    /** Conta as linhas dos métodos equals, hashCode e toString nas três classes clássicas. */
    private static long boilerplate() {
        long n = 0;
        for (String f : List.of("after/Money.java", "after/Cep.java", "after/Quantity.java")) {
            try {
                List<String> src = Files.readAllLines(SRC.resolve(f));
                boolean in = false;
                int depth = 0;
                for (String l : src) {
                    String t = l.strip();
                    if (!in && (t.startsWith("public boolean equals") || t.startsWith("public int hashCode")
                            || t.startsWith("public String toString"))) {
                        in = true;
                        depth = 0;
                        n++; // a linha do @Override acima
                    }
                    if (in) {
                        if (!t.isEmpty()) {
                            n++;
                        }
                        depth += count(t, '{') - count(t, '}');
                        if (depth == 0 && t.contains("}")) {
                            in = false;
                        }
                    }
                }
            } catch (IOException e) {
                return 0;
            }
        }
        return n;
    }

    private static int count(String s, char c) {
        return (int) s.chars().filter(x -> x == c).count();
    }
}
