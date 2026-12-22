package designpatterns.integration.splitter;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.integration.splitter.Itens.Cotacao;
import designpatterns.integration.splitter.Itens.Item;
import designpatterns.integration.splitter.after.Agregador;
import designpatterns.integration.splitter.after.Splitter;
import designpatterns.integration.splitter.before.CotacaoSequencial;
import designpatterns.integration.splitter.modern.Cotador;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Demo de Splitter e Aggregator com a cotação de prazo de um pedido de quatro itens, em 4 cenários.
 * Acompanhe a saída junto com docs/integration/54-splitter-aggregator.html.
 */
public class SplitterDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_splitterAggregator();
        scenario3_timeout();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: um laço, e o fornecedor lento (ou que falha) segura o pedido");
        Map<String, Integer> prazos = CotacaoSequencial.fornecedoresFake();
        say("tudo bem: prazo do pedido = %d dias", CotacaoSequencial.prazoDoPedido(Itens.PEDIDO.itens(), i -> prazos.get(i.sku())));
        try {
            CotacaoSequencial.prazoDoPedido(Itens.PEDIDO.itens(), i -> {
                if (i.sku().equals("caderno")) throw new IllegalStateException("forn-b fora do ar");
                return prazos.get(i.sku());
            });
        } catch (IllegalStateException e) {
            say("com forn-b fora do ar: %s → o pedido inteiro falha, até os itens que já tinham prazo", e.getMessage());
        }
    }

    static void scenario2_splitterAggregator() {
        title("Cenário 2 — Splitter e Aggregator: partes com correlação, respostas em qualquer ordem");
        var partes = Splitter.dividir(Itens.PEDIDO);
        partes.forEach(p -> say("parte %d/%d  correlação=%s  item=%s", p.indice() + 1, p.total(), p.correlacao(), p.item().sku()));
        var agregador = new Agregador(partes.size(), 5_000);
        // respostas chegam fora de ordem, com uma duplicata
        Cotacao[] chegadas = {new Cotacao("ped-9", "mochila", 7), new Cotacao("ped-9", "caneta", 2), new Cotacao("ped-9", "caneta", 2),
                new Cotacao("ped-9", "lapis", 2), new Cotacao("ped-9", "caderno", 3)};
        long t = 0;
        for (Cotacao c : chegadas) {
            var r = agregador.receber(c, t += 100);
            say("chegou %-8s → %s", c.sku(), r.map(x -> "grupo completo: prazo " + x.prazoDias() + " dias").orElse("ainda esperando"));
        }
        say("a duplicata de caneta foi ignorada, e a ordem de chegada não importou.");
    }

    static void scenario3_timeout() {
        title("Cenário 3 — Um fornecedor não responde: o agregador fecha com o que tem");
        var agregador = new Agregador(4, 5_000);
        agregador.receber(new Cotacao("ped-9", "caneta", 2), 0);
        agregador.receber(new Cotacao("ped-9", "lapis", 2), 100);
        agregador.receber(new Cotacao("ped-9", "caderno", 3), 200);
        say("t=2000 ms: %s", agregador.verificarPrazo("ped-9", 2_000).map(r -> "fechou").orElse("ainda dentro do limite"));
        var r = agregador.verificarPrazo("ped-9", 5_000).orElseThrow();
        say("t=5000 ms: fechou com %d de 4, completo=%s: %s", r.cotacoes().size(), r.completo(), r.prazoParaCliente());
        say("a mochila, o item mais lento, é a que não respondeu: o maior prazo que chegou (%d dias) é só um piso.", r.prazoDias());
        say("mostrar \"%d dias\" ao cliente prometeria menos do que a entrega vai levar.", r.prazoDias());
    }

    static void scenario4_modern() {
        title("Cenário 4 — Java moderno: CompletableFuture com prazo e falha como dado");
        ExecutorService pool = Executors.newFixedThreadPool(4);   // pool próprio, como no exemplo 45
        Cotador.Resposta r;
        try {
            r = Cotador.cotar(Itens.PEDIDO, (Item i) -> {
                if (i.sku().equals("mochila")) {
                    try {
                        Thread.sleep(2_000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                if (i.sku().equals("caderno")) throw new IllegalStateException("forn-b fora do ar");
                return 2;
            }, 300, pool);
        } finally {
            pool.shutdownNow();                                     // interrompe a chamada da mochila, que ficou para trás
        }
        r.partes().forEach(p -> say("%s", texto(p)));
        say("completa=%s, prazo para o cliente: %s", r.completa(), r.prazoParaCliente());
        say("em vez de abortar tudo, cada parte falha por conta própria e o pedido segue com o que existe.");
    }

    private static String texto(Cotador.Parte p) {
        return switch (p) {
            case Cotador.Parte.Pronta pronta -> pronta.item().sku() + ": " + pronta.prazoDias() + " dias";
            case Cotador.Parte.Falhou falhou -> falhou.item().sku() + ": falhou (" + falhou.motivo() + ")";
        };
    }
}
