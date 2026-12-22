package designpatterns.ui.store.modern;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** Store com ações seladas, estado imutável, middleware e histórico para voltar no tempo. */
public final class Tarefas {

    private Tarefas() {
    }

    // <region modern>
    public record Tarefa(int id, String titulo, boolean feita) { }

    public record Estado(List<Tarefa> tarefas, int proximoId) {
        public Estado {
            tarefas = List.copyOf(tarefas);
        }
    }

    public sealed interface Acao {
        record Adicionar(String titulo) implements Acao { }
        record Concluir(int id) implements Acao { }
        record Remover(int id) implements Acao { }
    }

    public static Estado reduzir(Estado e, Acao a) {
        return switch (a) {
            case Acao.Adicionar(var titulo) -> {
                var novas = new ArrayList<>(e.tarefas());
                novas.add(new Tarefa(e.proximoId(), titulo, false));
                yield new Estado(novas, e.proximoId() + 1);
            }
            case Acao.Concluir(var id) -> new Estado(e.tarefas().stream()
                    .map(t -> t.id() == id ? new Tarefa(t.id(), t.titulo(), true) : t).toList(), e.proximoId());
            case Acao.Remover(var id) -> new Estado(e.tarefas().stream().filter(t -> t.id() != id).toList(), e.proximoId());
        };
    }

    public static final class Loja {
        private final List<Estado> historico = new ArrayList<>(List.of(new Estado(List.of(), 1)));
        private final List<Acao> registro = new ArrayList<>();
        private int posicao = 0;
        private UnaryOperator<Consumer<Acao>> middleware = proximo -> proximo;

        public Estado estado() {
            return historico.get(posicao);
        }

        /** As ações que levam do estado inicial ao atual: as desfeitas não entram. */
        public List<Acao> registro() {
            return List.copyOf(registro.subList(0, posicao));
        }

        /** Cada middleware novo envolve os anteriores: o primeiro registrado é o primeiro a ver a ação. */
        public void usar(UnaryOperator<Consumer<Acao>> m) {
            var anteriores = middleware;
            middleware = proximo -> anteriores.apply(m.apply(proximo));
        }

        public void despachar(Acao a) {
            middleware.apply(this::aplicar).accept(a);
        }

        private void aplicar(Acao a) {
            historico.subList(posicao + 1, historico.size()).clear();     // uma ação nova descarta o "futuro"
            registro.subList(posicao, registro.size()).clear();           // e as ações que levavam a ele
            historico.add(reduzir(estado(), a));
            registro.add(a);
            posicao++;
        }

        public boolean voltar() {
            if (posicao == 0) return false;
            posicao--;
            return true;
        }

        public boolean avancar() {
            if (posicao == historico.size() - 1) return false;
            posicao++;
            return true;
        }
    }
    // </region>
}
