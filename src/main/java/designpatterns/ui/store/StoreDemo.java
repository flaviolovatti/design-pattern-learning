package designpatterns.ui.store;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.title;

import designpatterns.ui.store.after.Store;
import designpatterns.ui.store.before.ListaMutavel;
import designpatterns.ui.store.modern.Tarefas;
import designpatterns.ui.store.modern.Tarefas.Acao;
import designpatterns.ui.store.modern.Tarefas.Estado;

import java.util.List;
import java.util.Locale;

/**
 * Demo de Store e reducer (Flux/Redux) com uma lista de tarefas, em 4 cenários.
 * Acompanhe a saída junto com docs/ui/57-store-reducer.html.
 */
public class StoreDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_modern();
        scenario4_replay();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: uma lista mutável compartilhada");
        var lista = new ListaMutavel();
        lista.adicionar("Comprar café");
        lista.adicionar("Pagar boleto");
        lista.remover(1);
        lista.adicionar("Ligar para o banco");
        lista.tarefas.forEach(t -> say("id %d %s", t.id, t));
        say("ids repetidos: duas tarefas com id 2. concluir(2) marca as duas.");
        lista.concluir(2);
        lista.tarefas.forEach(t -> say("id %d %s", t.id, t));
        say("e não há como saber que ação levou a este estado, nem como desfazer.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: um Store genérico com um reducer puro");
        Store<Integer, String> contador = new Store<>(0, (n, acao) -> switch (acao) {
            case "mais" -> n + 1;
            case "menos" -> n - 1;
            default -> n;
        });
        contador.inscrever(n -> say("estado → %d", n));
        contador.despachar("mais");
        contador.despachar("mais");
        contador.despachar("menos");
        say("o reducer é uma função (estado, ação) → estado: testável sem Store e sem tela.");
    }

    static void scenario3_modern() {
        title("Cenário 3 — Java moderno: ações seladas, estado imutável, middleware e histórico");
        var loja = new Tarefas.Loja();
        loja.usar(proximo -> acao -> {
            say("→ ação %s", acao);
            proximo.accept(acao);
        });
        loja.despachar(new Acao.Adicionar("Comprar café"));
        loja.despachar(new Acao.Adicionar("Pagar boleto"));
        loja.despachar(new Acao.Concluir(1));
        loja.despachar(new Acao.Remover(2));
        say("estado: %s", loja.estado().tarefas());
        loja.voltar();
        say("voltar:  %s", loja.estado().tarefas());
        loja.voltar();
        say("voltar:  %s", loja.estado().tarefas());
        loja.avancar();
        say("avançar: %s", loja.estado().tarefas());
    }

    static void scenario4_replay() {
        title("Cenário 4 — O registro de ações reproduz o estado (e o bug de um usuário)");
        var loja = new Tarefas.Loja();
        loja.despachar(new Acao.Adicionar("A"));
        loja.despachar(new Acao.Adicionar("B"));
        loja.voltar();                                   // o usuário desfaz o B antes de seguir
        loja.despachar(new Acao.Adicionar("C"));
        loja.despachar(new Acao.Remover(1));
        List<Acao> registro = loja.registro();
        say("registro de %d ações: %s", registro.size(), registro);
        Estado refeito = new Estado(List.of(), 1);
        for (Acao a : registro) refeito = Tarefas.reduzir(refeito, a);
        say("estado refeito do zero: %s", refeito.tarefas());
        say("idêntico ao da loja: %s", refeito.equals(loja.estado()));
        say("o B desfeito saiu do registro junto com o futuro do histórico: se ficasse, o replay traria uma tarefa a mais.");
    }
}
