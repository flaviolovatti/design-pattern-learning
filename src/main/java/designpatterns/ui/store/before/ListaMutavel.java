package designpatterns.ui.store.before;

import java.util.ArrayList;
import java.util.List;

/** Várias partes da tela mexem direto na mesma lista mutável: ninguém sabe quem mudou o quê, nem como se chegou a este estado. */
public final class ListaMutavel {

    public static final class Tarefa {
        public final int id;
        public String titulo;
        public boolean feita;

        public Tarefa(int id, String titulo) {
            this.id = id;
            this.titulo = titulo;
        }

        @Override
        public String toString() {
            return (feita ? "[x] " : "[ ] ") + titulo;
        }
    }

    // <region before>
    public final List<Tarefa> tarefas = new ArrayList<>();    // qualquer parte da tela lê e altera

    public void adicionar(String titulo) {
        tarefas.add(new Tarefa(tarefas.size() + 1, titulo));   // ids repetem depois de remover
    }

    public void concluir(int id) {
        for (Tarefa t : tarefas) if (t.id == id) t.feita = true;
    }

    public void remover(int id) {
        tarefas.removeIf(t -> t.id == id);
    }
    // </region>
}
