package designpatterns.principles.ocp;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.principles.ocp.after.DiscountEngine;
import designpatterns.principles.ocp.after.DiscountRule;
import designpatterns.principles.ocp.before.BannerText;
import designpatterns.principles.ocp.before.Campaign;
import designpatterns.principles.ocp.before.CampaignReport;
import designpatterns.principles.ocp.before.DiscountCalculator;
import designpatterns.principles.ocp.modern.CompileCheck;
import designpatterns.principles.ocp.modern.Promotions;
import designpatterns.principles.ocp.modern.RuleConfig;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Demo do Open/Closed com o motor de descontos do checkout em 4 cenários.
 * Acompanhe a saída junto com docs/principles/34-ocp.html.
 */
public class OcpDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_sealed();
        scenario4_data();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o switch que cresce a cada Black Friday");
        DiscountCalculator calc = new DiscountCalculator();

        section("Campanhas de sempre: 10% em eletrônicos, leve 3 pague 2 em moda, R$ 30 acima de R$ 400, frete grátis acima de R$ 299");
        table(c -> calc.quote(c, designpatterns.principles.ocp.before.Campaigns.regular()), Sample.EXPECTED_V1);

        section("A Black Friday entra no meio do switch (case PROGRESSIVE) e esquece o break");
        long lost = table(c -> calc.quote(c, designpatterns.principles.ocp.before.Campaigns.blackFriday()), Sample.EXPECTED_BLACK_FRIDAY);
        say("💥 O case PROGRESSIVE cai no FREE_SHIPPING com minCents = 0: frete grátis para todo mundo.");
        say("💥 %s de frete dado de graça em 2 dos 5 pedidos (a caneca de R$ 39,90 inclusive).", brl(lost));

        section("Os outros switches sobre o mesmo tipo");
        Campaign progressive = designpatterns.principles.ocp.before.Campaigns.blackFriday().get(2);
        say("CampaignReport.label(PROGRESSIVE) → %s   (este foi lembrado)", CampaignReport.label(progressive));
        try {
            say("BannerText.of(PROGRESSIVE) → %s", BannerText.of(progressive));
        } catch (IllegalArgumentException e) {
            say("💥 BannerText.of(PROGRESSIVE) → %s: a home cai na abertura da Black Friday.", e.getMessage());
        }
        say("Para uma campanha nova: 3 arquivos editados (Campaign, DiscountCalculator, CampaignReport) e 1 esquecido (BannerText).");

        section("A suíte antiga depois da edição");
        List<OldTests.Result> old = OldTests.run(c -> calc.quote(c, designpatterns.principles.ocp.before.Campaigns.regular()));
        say("%d de %d verdes. Nenhum teste antigo tem a campanha nova, e o bug só aparece com ela.", OldTests.passed(old), old.size());
        say("Mesmo assim os 5 testes precisam ser revistos: todos passam pelo método que foi editado.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: uma classe por campanha e um motor que não muda");
        DiscountEngine regular = new DiscountEngine(designpatterns.principles.ocp.after.Campaigns.regular());
        DiscountEngine blackFriday = new DiscountEngine(designpatterns.principles.ocp.after.Campaigns.blackFriday());

        section("Campanhas de sempre");
        table(regular::quote, Sample.EXPECTED_V1);

        section("Black Friday: ProgressiveTiers.java (novo) + a lista blackFriday() no registro");
        table(blackFriday::quote, Sample.EXPECTED_BLACK_FRIDAY);
        Quote ntb = blackFriday.quote(Sample.carts().get(2));
        say("P-503 em detalhe: %s", String.join(" · ", ntb.lines()));

        section("Banner e relatório vêm da própria regra");
        for (DiscountRule r : blackFriday.rules()) {
            say("%-18s %s", r.reportLabel(), r.banner());
        }
        say("banner() é abstrato na interface: uma campanha sem banner não compila.");

        section("O que mudou para a campanha entrar");
        say("1 arquivo novo (ProgressiveTiers), 1 lista nova no registro (Campaigns.blackFriday).");
        say("0 linhas alteradas em DiscountEngine, CategoryPercent, BuyThreePayTwo, FixedOffAbove e FreeShippingAbove.");
        List<OldTests.Result> old = OldTests.run(regular::quote);
        say("Suíte antiga: %d de %d verdes, sem precisar ser revista: o código que ela cobre não mudou.", OldTests.passed(old), old.size());
    }

    static void scenario3_sealed() {
        title("Cenário 3 — Moderno: hierarquia selada, fechada de propósito");
        section("Os mesmos totais, com records e switch exaustivo");
        table(c -> Promotions.quote(c, Promotions.blackFriday()), Sample.EXPECTED_BLACK_FRIDAY);

        section("Operação nova: o texto legal do e-mail de marketing");
        for (Promotions.Campaign c : Promotions.blackFriday()) {
            say("%-15s %s", Promotions.reportLabel(c), Promotions.legalText(c));
        }
        say("1 função nova (legalText), 0 records alterados.");
        int kinds = designpatterns.principles.ocp.after.Campaigns.blackFriday().size();
        say("No desenho com interface, a mesma operação é um método novo em DiscountRule e %d classes alteradas.", kinds);

        section("Tipo novo: o compilador lista o que falta");
        say("Progressive entra no permits, e o switch do banner não trata o caso:");
        say("💥 javac → %s", CompileCheck.firstError().orElse("compilou (não deveria)"));
        say("No antes, o mesmo esquecimento virou exceção em produção. Aqui não sai do build.");

        section("Expression problem: cada desenho escolhe o que fica barato");
        say("%-28s %-34s %s", "desenho", "adicionar um TIPO de campanha", "adicionar uma OPERAÇÃO");
        say("%-28s %-34s %s", "switch sobre String (antes)", "editar 3 switches; esquece 1", "1 switch novo");
        say("%-28s %-34s %s", "interface (depois)", "1 classe nova", "interface + " + kinds + " classes");
        say("%-28s %-34s %s", "sealed + switch (moderno)", "editar cada switch; o javac lista", "1 função nova");
    }

    static void scenario4_data() {
        title("Cenário 4 — Campanhas como dados, e onde o OCP não alcança");
        section("Dia das Mães sem compilar nada: uma linha na configuração");
        List<String> config = List.of(
                "percent categoria=ELETRONICOS pct=10",
                "percent categoria=CASA pct=15",
                "frete minimo=299");
        List<Promotions.Campaign> mothersDay = RuleConfig.parse(config);
        config.forEach(l -> say("  %s", l));
        Quote mug = Promotions.quote(Sample.carts().get(3), mothersDay);
        say("P-504 (caneca R$ 39,90): %s → total %s", String.join(" · ", mug.lines()), brl(mug.total()));
        Quote bf = Promotions.quote(Sample.carts().get(2), RuleConfig.parse(List.of(
                "percent categoria=ELETRONICOS pct=10", "progressivo faixas=500:5,1000:10", "fixo minimo=400 valor=30", "frete minimo=299")));
        say("P-503 com a Black Friday vinda da configuração: total %s (o mesmo do código)", brl(bf.total()));

        section("Comportamento novo continua sendo código");
        try {
            RuleConfig.parse(List.of("cashback pct=5"));
        } catch (IllegalArgumentException e) {
            say("💥 %s", e.getMessage());
        }
        say("Dados abrem para instâncias e combinações. Um tipo de desconto novo ainda pede um record e um parser.");

        section("Mudança fora do eixo previsto: a nota fiscal pede o desconto rateado por item");
        int kinds = designpatterns.principles.ocp.after.Campaigns.blackFriday().size();
        say("Cada campanha precisa devolver quanto tirou de cada item, e não só do pedido.");
        say("antes: os %d cases do switch · depois: Adjustment + %d classes · moderno: os %d cases de orderOff", kinds, kinds, kinds);
        say("O OCP protege o eixo de mudança que você previu (campanha nova). Para os outros, todo desenho paga.");
    }

    /** Imprime os cinco pedidos e devolve quanto o desenho cobrou a menos do que o esperado. */
    private static long table(Function<Cart, Quote> pricing, Map<String, Long> expected) {
        say("%-7s %-22s %12s %12s %10s %12s  %s", "pedido", "itens", "subtotal", "desconto", "frete", "total", "esperado");
        long lost = 0;
        for (Cart c : Sample.carts()) {
            Quote q = pricing.apply(c);
            long exp = expected.get(c.id());
            boolean ok = q.total() == exp;
            lost += Math.max(0, exp - q.total());
            say("%-7s %-22s %12s %12s %10s %12s  %s", c.id(), c.label(), brl(q.subtotal()), "-" + brl(q.discount()),
                    brl(q.shipping()), brl(q.total()), ok ? "✓" : "💥 " + brl(exp));
        }
        return lost;
    }
}
