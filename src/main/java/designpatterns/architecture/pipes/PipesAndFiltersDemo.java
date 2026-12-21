package designpatterns.architecture.pipes;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.pipes.after.Context;
import designpatterns.architecture.pipes.after.Filters;
import designpatterns.architecture.pipes.after.ImportedOrder;
import designpatterns.architecture.pipes.after.Importers;
import designpatterns.architecture.pipes.after.Pipeline;
import designpatterns.architecture.pipes.after.PricedOrder;
import designpatterns.architecture.pipes.after.Rejects;
import designpatterns.architecture.pipes.before.OrderImporter;
import designpatterns.architecture.pipes.before.OrderImporterWithRiskArea;
import designpatterns.architecture.pipes.modern.Import;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Pipes and Filters com a importação do arquivo de pedidos de um marketplace, em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/32-pipes-and-filters.html.
 */
public class PipesAndFiltersDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_newStageAndOrder();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: um laço que faz tudo");
        section("Importação do arquivo de hoje (10.000 linhas)");
        PartnerFile file = new PartnerFile(false);
        FreightService freight = new FreightService();
        OrderStore store = new OrderStore();
        List<String> lines = file.readAll();
        say("linhas em memória ao mesmo tempo: %,d (o arquivo inteiro numa List)", file.peakLinesHeld());
        try {
            new OrderImporter(new Catalog(), freight, store).importFile(lines);
        } catch (RuntimeException e) {
            say("💥 %s: %s", e.getClass().getSimpleName(), e.getMessage());
            say("   Em que linha? A exceção não diz. (Foi a %,d: \"%s\".)", PartnerFile.TRUNCATED_AT, lines.get(PartnerFile.TRUNCATED_AT - 1));
        }
        say("💥 Importação abortada com %,d pedidos já gravados e %,d chamadas de frete pagas.", store.size(), freight.calls());

        section("O parceiro corrige a linha e reenvia; rodamos de novo");
        List<String> fixed = new PartnerFile(true).readAll();
        new OrderImporter(new Catalog(), freight, store).importFile(fixed);
        say("tabela: %,d linhas, %,d delas pedidos repetidos", store.size(), store.duplicates());
        say("💥 O dedupe do laço é um HashSet local: não sabe o que a execução anterior gravou.");
        int distinct = store.size() - store.duplicates();
        say("Das 10.000 linhas, %,d viraram pedido. As outras %,d: duplicadas, CEP ruim, SKU inexistente?", distinct, PartnerFile.LINES - distinct);
        say("💥 O laço descarta com continue e não conta nada: não dá para responder ao parceiro.");

        section("Etapa nova: bloquear CEP de área de risco (05500 a 05599)");
        OrderStore store2 = new OrderStore();
        try {
            new OrderImporterWithRiskArea(new Catalog(), new FreightService(), store2).importFile(fixed);
        } catch (RuntimeException e) {
            say("💥 %s: %s", e.getClass().getSimpleName(), e.getMessage());
        }
        say("💥 Abortou com %,d pedidos gravados. O if novo entrou logo depois do split, antes da validação do CEP;", store2.size());
        say("   a linha 303 tem \"10O93-303\" (letra O), que antes era descartada mais abaixo e agora derruba o parseInt.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: filtros e pipes");
        PartnerFile file = new PartnerFile(false);
        FreightService freight = new FreightService();
        OrderStore store = new OrderStore();
        Pipeline<String, PricedOrder> pipe = Importers.standard(new Catalog(), freight);
        say("etapas: %s", String.join(" → ", pipe.stageNames()));

        section("O mesmo arquivo de hoje, com a linha truncada");
        Pipeline.Report r = pipe.run(file.open(), p -> store.upsert(p.toRow()));
        say("linhas em memória ao mesmo tempo: %d (lidas uma por vez)", file.peakLinesHeld());
        printStages(r);
        say("O estado que fica é o do deduplicar: %,d ids de pedido, não as linhas.", r.stages().get(3).out());
        say("gravados: %,d · rejeitados: %,d · chamadas de frete: %,d", r.written(), r.rejects().size(), freight.calls());
        say("A linha 7.312 não derrubou nada: foi para os rejeitados, e as 2.688 linhas seguintes foram processadas normalmente.");

        section("Os rejeitados (dead letter), um de cada motivo");
        printOnePerReason(r.rejects());

        section("O parceiro reenvia o arquivo corrigido");
        Pipeline.Report r2 = Importers.standard(new Catalog(), freight).run(new PartnerFile(true).open(), p -> store.upsert(p.toRow()));
        say("gravados nesta execução: %,d · tabela: %,d pedidos, %d repetidos", r2.written(), store.size(), store.duplicates());
        say("O destino grava por upsert (pelo id do pedido): reprocessar é seguro, e só o MKT-07312 entrou de novo.");
    }

    static void scenario3_newStageAndOrder() {
        title("Cenário 3 — Etapa nova e a ordem das etapas");
        section("Bloquear área de risco: uma linha na montagem");
        say("Importers.withRiskArea: ... .then(new Normalize()).then(new BlockRiskArea()).then(dedupe()) ...");
        FreightService freight = new FreightService();
        Pipeline.Report r = Importers.withRiskArea(new Catalog(), freight).run(new PartnerFile(true).open(), p -> { });
        printStages(r);
        say("A etapa entra depois de normalizar, que garante o formato NNNNN-NNN: o CEP com letra já saiu em validar.");

        section("O filtro testado sozinho, sem arquivo, sem banco");
        Rejects rej = new Rejects();
        var block = new Filters.BlockRiskArea();
        for (String cep : List.of("05501-005", "05499-999", "05600-000")) {
            ImportedOrder in = new ImportedOrder("T-1", "SKU-100", 1, 1_000, cep);
            Object outcome = block.process(in, Context.forTest(1, rej));
            say("%s → %s", cep, outcome == null ? "recusado (" + rej.all().get(rej.size() - 1).reason() + ")" : "passa");
        }

        section("Mesmas etapas, outra ordem: quantas cotações de frete?");
        FreightService f1 = new FreightService();
        Importers.freightBeforeDedupe(new Catalog(), f1).run(new PartnerFile(true).open(), p -> { });
        FreightService f2 = new FreightService();
        Importers.standard(new Catalog(), f2).run(new PartnerFile(true).open(), p -> { });
        say("frete antes do dedupe (como o laço fazia): %,d chamadas", f1.calls());
        say("dedupe antes do frete:                     %,d chamadas (−%d, uma por linha repetida)", f2.calls(), f1.calls() - f2.calls());
        say("Reordenar é trocar duas linhas da montagem. O compilador confere que os tipos ainda encaixam.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: Line selado, funções compostas e Stream");
        FreightService freight = new FreightService();
        OrderStore store = new OrderStore();
        Import.Summary s = Import.run(Import.lines(false), Import.pipeline(new Catalog(), freight), store);
        say("gravados: %,d · rejeitados: %,d · chamadas de frete: %,d", s.written(), s.rejected().size(), freight.calls());
        say("rejeitados por etapa: %s", s.rejectedByStage());
        Import.Rejected<?> truncated = s.rejected().stream().filter(x -> x.lineNo() == PartnerFile.TRUNCATED_AT).findFirst().orElseThrow();
        say("linha %,d → Rejected(etapa \"%s\", %s)", truncated.lineNo(), truncated.stage(), truncated.reason());
        say("O Pipeline do cenário 3 com o arquivo de hoje: os 9.920 menos o MKT-07312. Sem classe Pipeline nem null:");
        say("cada etapa é uma função Ok → Line; stage(...) deixa os Rejected passarem; andThen compõe;");
        say("e o switch final sobre Line selado não compila se um dos casos ficar sem tratamento.");
    }

    private static void printStages(Pipeline.Report r) {
        say("%-24s %8s %8s %10s", "etapa", "entrou", "saiu", "rejeitou");
        for (Pipeline.StageStats st : r.stages()) {
            say("%-24s %,8d %,8d %,10d", st.name(), st.in(), st.out(), st.dropped());
        }
    }

    private static void printOnePerReason(Rejects rejects) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Rejects.Reject x : rejects.all()) {
            String kind = x.reason().replaceAll(":.*| \\d+$", "");
            if (seen.add(kind)) {
                say("linha %,6d · %-15s · %s", x.lineNo(), x.stage(), x.reason());
            }
        }
    }
}
