package designpatterns.behavioral.memento;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.memento.after.QuoteHistory;
import designpatterns.behavioral.memento.before.Line;
import designpatterns.behavioral.memento.before.QuoteVersions;
import designpatterns.behavioral.memento.modern.Quote.Discount;
import designpatterns.behavioral.memento.modern.Versions;

import java.util.Locale;

/**
 * Demo do Memento com versões de uma cotação B2B em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/19-memento.html.
 */
public class MementoDemo {

    static final String NB = "NB-14";
    static final String MON = "MON-27";
    static final String MARTA = "Marta (diretora comercial)";

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_caretaker();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o histórico lê e escreve os campos da cotação");
        var q = new designpatterns.behavioral.memento.before.Quote("Q-1042");
        q.addLine(NB, "Notebook 14 pol i7", 50, 420_000);
        q.addLine(MON, "Monitor 27 pol", 50, 110_000);
        q.applyDiscount(10, null);
        QuoteVersions versions = new QuoteVersions();
        versions.save(q, "v1 enviada");
        print("v1 enviada ao cliente", q);

        q.changeQty(NB, 80);
        q.applyDiscount(18, MARTA);
        versions.save(q, "v2 aprovada");
        print("v2: cliente pediu 80 notebooks, desconto de 18% aprovado", q);

        section("O cliente recusa a v2: \"voltem para a proposta original\"");
        versions.restore(q, "v1 enviada");
        print("depois de restaurar a v1", q);
        say("💥 A v1 tinha 50 notebooks; a restaurada tem %d. new ArrayList<>(getLines()) copiou a lista,", q.getLines().get(0).getQty());
        say("   mas os itens são os mesmos objetos: changeQty(80) mudou a cotação e a versão salva.");
        say("💥 Total exibido %s, total dos itens %s: o total foi restaurado como número.", brl(q.getTotalCents()), brl(q.realTotalCents()));
        say("💥 E a v1 restaurada aparece aprovada por %s: a aprovação da v2 ficou, porque a versão não a guardou.", q.getApprovedBy());

        section("Duplicar a v2 para a filial");
        var copy = new designpatterns.behavioral.memento.before.Quote("Q-1042-filial");
        versions.restore(copy, "v2 aprovada");
        say("Q-1042-filial: desconto %d%%, aprovado por: %s", copy.getDiscountPct(), copy.getApprovedBy());
        say("💥 18%% sem aprovação. approvedBy foi criado depois do histórico, e ninguém o incluiu na versão;");
        say("   setDiscountPct aceitou porque precisa aceitar qualquer coisa para o restore funcionar.");
        Line shared = copy.getLines().get(1);
        shared.setQty(10);
        say("💥 E as duas cotações dividem os itens: mudar os monitores da filial para 10 deixou a Q-1042 com %d.",
                q.getLines().get(1).getQty());
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: a cotação salva e restaura a si mesma");
        var q = new designpatterns.behavioral.memento.after.Quote("Q-1042");
        q.addLine(NB, "Notebook 14 pol i7", 50, 420_000);
        q.addLine(MON, "Monitor 27 pol", 50, 110_000);
        q.applyDiscount(10, null);
        QuoteHistory history = new QuoteHistory();
        history.checkpoint(q, "v1 enviada");
        print("v1 enviada ao cliente", q);

        q.changeQty(NB, 80);
        q.applyDiscount(18, MARTA);
        history.checkpoint(q, "v2 aprovada");
        print("v2: 80 notebooks, 18% aprovado", q);

        section("O cliente recusa a v2");
        history.restore(q, "v1 enviada");
        print("depois de restaurar a v1", q);
        say("50 notebooks, total calculado, aprovação removida junto: o memento guardou tudo, inclusive o que");
        say("o histórico nem sabe que existe.");

        section("O memento continua intacto depois de restaurado");
        q.changeQty(MON, 60);
        say("Editando a v1 restaurada: monitores = %d", q.lines().get(1).qty());
        history.restore(q, "v1 enviada");
        say("Restaurando a v1 de novo: monitores = %d. restore() copia os itens outra vez.", q.lines().get(1).qty());
        history.restore(q, "v2 aprovada");
        print("e a v2, se o cliente mudar de ideia", q);
    }

    static void scenario3_caretaker() {
        title("Cenário 3 — O zelador não sabe o que guarda, e quanto isso custa");
        var q = new designpatterns.behavioral.memento.after.Quote("Q-1042");
        q.addLine(NB, "Notebook 14 pol i7", 50, 420_000);
        QuoteHistory history = new QuoteHistory();
        history.checkpoint(q, "v1 enviada");
        say("QuoteHistory vê só label() e lineCount(). Ler o desconto de um memento não compila:");
        say("os campos são private e o construtor também. Campo novo na cotação = zero mudanças no histórico.");

        section("Memento de uma cotação, restaurado em outra");
        var other = new designpatterns.behavioral.memento.after.Quote("Q-2001");
        try {
            other.restore(history.find("v1 enviada"));
        } catch (IllegalArgumentException e) {
            say("✗ %s", e.getMessage());
        }

        section("Autosave a cada edição: 200 edições numa cotação de 300 itens");
        var big = new designpatterns.behavioral.memento.after.Quote("Q-3000");
        for (int i = 0; i < 300; i++) big.addLine("SKU-" + i, "item " + i, 1, 1_000);
        QuoteHistory unlimited = new QuoteHistory();
        QuoteHistory capped = new QuoteHistory(20);
        for (int i = 1; i <= 200; i++) {
            big.changeQty("SKU-" + (i % 300), 1 + i);
            unlimited.checkpoint(big, "edição " + i);
            capped.checkpoint(big, "edição " + i);
        }
        say("sem limite:      %3d mementos, %,7d itens copiados e guardados", unlimited.labels().size(), unlimited.retainedLines());
        say("limite de 20:    %3d mementos, %,7d itens copiados e guardados", capped.labels().size(), capped.retainedLines());
        try {
            capped.find("edição 1");
        } catch (IllegalArgumentException e) {
            say("✗ %s", e.getMessage());
        }
        say("Cada memento é a cotação inteira, e cada edição mudou um item só. O Command (04) guardaria");
        say("200 deltas; o pacote modern compartilha os 299 itens que não mudaram.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: a cotação imutável é o próprio memento");
        Versions versions = new Versions();
        var v1 = versions.save("v1 enviada", designpatterns.behavioral.memento.modern.Quote.of("Q-1042")
                .withLine(new designpatterns.behavioral.memento.modern.Quote.Line(NB, "Notebook 14 pol i7", 50, 420_000))
                .withLine(new designpatterns.behavioral.memento.modern.Quote.Line(MON, "Monitor 27 pol", 50, 110_000))
                .withDiscount(new Discount.Standard(10)));
        var v2 = versions.save("v2 aprovada", v1.withQty(NB, 80).withDiscount(new Discount.Approved(18, MARTA)));
        for (var v : versions.all()) {
            var quote = v.quote();
            say("%-12s %d notebooks, %d monitores, total %s, desconto %s", v.label(), quote.lines().get(0).qty(), quote.lines().get(1).qty(),
                    brl(quote.totalCents()), describe(quote.discount()));
        }
        say("Restaurar a v1 é versions.get(\"v1 enviada\"): nada para copiar, nada que tenha mudado no lugar.");

        section("O que mudou é novo, o resto é compartilhado");
        say("notebooks: v1 e v2 são o mesmo objeto?  %s", v1.lines().get(0) == v2.lines().get(0));
        say("monitores: v1 e v2 são o mesmo objeto?  %s", v1.lines().get(1) == v2.lines().get(1));
        say("Compartilhar é seguro porque Line é um record imutável. 200 edições criam 200 itens novos,");
        say("não 60.000. (A lista de referências ainda é copiada; coleções persistentes evitam até isso.)");

        section("A alçada de desconto como tipo");
        try {
            new Discount.Standard(18);
        } catch (IllegalArgumentException e) {
            say("✗ new Discount.Standard(18): %s", e.getMessage());
        }
        var filial = new designpatterns.behavioral.memento.modern.Quote("Q-1042-filial", v2.lines(), v2.discount());
        say("Duplicar a v2 para a filial leva a aprovação junto: %s", describe(filial.discount()));
    }

    /** Exaustivo sobre a alçada selada: um tipo de desconto novo não compila sem descrição. */
    private static String describe(Discount d) {
        return switch (d) {
            case Discount.Standard(int pct) -> pct + "%";
            case Discount.Approved(int pct, String by) -> pct + "%, aprovado por " + by;
        };
    }

    private static void print(String label, designpatterns.behavioral.memento.before.Quote q) {
        say("%s:", label);
        for (Line l : q.getLines()) say("    %-7s %-20s %3d × %12s", l.getSku(), l.getDescription(), l.getQty(), brl(l.getUnitCents()));
        say("    desconto %d%%%s, total %s", q.getDiscountPct(), q.getApprovedBy() == null ? "" : " (" + q.getApprovedBy() + ")", brl(q.getTotalCents()));
    }

    private static void print(String label, designpatterns.behavioral.memento.after.Quote q) {
        say("%s:", label);
        for (var l : q.lines()) say("    %-7s %-20s %3d × %12s", l.sku(), l.description(), l.qty(), brl(l.unitCents()));
        say("    desconto %d%%%s, total %s", q.discountPct(), q.approvedBy().map(a -> " (" + a + ")").orElse(""), brl(q.totalCents()));
    }
}
