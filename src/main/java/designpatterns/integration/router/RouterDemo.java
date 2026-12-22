package designpatterns.integration.router;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.integration.router.after.RoteadorPorConteudo;
import designpatterns.integration.router.before.ProcessadorDePedidos;
import designpatterns.integration.router.modern.RoteadorSelado;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo do Content-Based Router com pedidos de uma loja, em 4 cenários.
 * Acompanhe a saída junto com docs/integration/53-content-based-router.html.
 */
public class RouterDemo {

    static final List<Pedido> PEDIDOS = List.of(
            new Pedido("p1", "FISICO", 12_000, "BR"), new Pedido("p2", "DIGITAL", 4_900, "BR"),
            new Pedido("p3", "ASSINATURA", 2_900, "BR"), new Pedido("p4", "FISICO", 30_000, "PT"),
            new Pedido("p5", "VALE-PRESENTE", 5_000, "BR"));

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_newDestination();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o processador conhece os destinos, e dois pedidos somem");
        var proc = new ProcessadorDePedidos();
        PEDIDOS.forEach(proc::processar);
        say("logística: %s", proc.logistica);
        say("licenças:  %s", proc.licencas);
        say("p3 (assinatura) e p5 (vale-presente) não foram para lugar nenhum, e ninguém foi avisado.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: as regras num roteador, e o que não casa vai para um canal de inválidos");
        List<String> logistica = new ArrayList<>(), licencas = new ArrayList<>(), invalidas = new ArrayList<>();
        var r = new RoteadorPorConteudo(p -> invalidas.add(p.id()))
                .quando("logistica", p -> p.tipo().equals("FISICO"), p -> logistica.add(p.id()))
                .quando("licencas", p -> p.tipo().equals("DIGITAL"), p -> licencas.add(p.id()));
        PEDIDOS.forEach(p -> say("%s → %s", p.id(), r.rotear(p)));
        say("inválidas: %s (alguém precisa olhar, em vez de o pedido sumir)", invalidas);
    }

    static void scenario3_newDestination() {
        title("Cenário 3 — Um destino novo é uma regra nova, e quem envia não muda");
        List<String> cobranca = new ArrayList<>(), invalidas = new ArrayList<>();
        var r = new RoteadorPorConteudo(p -> invalidas.add(p.id()))
                .quando("logistica", p -> p.tipo().equals("FISICO"), p -> { })
                .quando("licencas", p -> p.tipo().equals("DIGITAL"), p -> { })
                .quando("cobranca-recorrente", p -> p.tipo().equals("ASSINATURA"), p -> cobranca.add(p.id()))
                .quando("alta-vigilancia", p -> p.valor() >= 30_000, p -> { });
        PEDIDOS.forEach(p -> say("%s → %s", p.id(), r.rotear(p)));
        say("cobrança recorrente recebeu %s; inválidas: %s", cobranca, invalidas);
        say("atenção à ordem: p4 (R$ 300,00 físico) foi para logística antes de chegar na regra de alta vigilância.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Java moderno: o roteador é um switch exaustivo");
        List<String> log = new ArrayList<>();
        var d = new RoteadorSelado.Destinos(p -> log.add("L:" + p.id()), p -> log.add("D:" + p.id()), p -> log.add("R:" + p.id()), p -> log.add("A:" + p.id()));
        List<RoteadorSelado.Pedido> lote = List.of(
                new RoteadorSelado.Pedido.Fisico("p1", 12_000, "BR"), new RoteadorSelado.Pedido.Digital("p2", 4_900),
                new RoteadorSelado.Pedido.Assinatura("p3", 2_900, 12), new RoteadorSelado.Pedido.Fisico("p4", 30_000, "PT"));
        lote.forEach(p -> say("%s → %s", p.id(), RoteadorSelado.rotear(p, d)));
        say("entregas: %s", log);
        say("um quinto tipo de pedido, sem destino no switch, faz o projeto deixar de compilar.");
        say("mas o compilador só protege depois que a mensagem virou um tipo Java. O JSON que chega com tipo VALE_PRESENTE");
        say("ainda precisa ir para o canal de inválidas na conversão, antes do switch.");
    }
}
