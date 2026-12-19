package designpatterns.behavioral.command;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.command.after.DeleteText;
import designpatterns.behavioral.command.after.History;
import designpatterns.behavioral.command.after.InsertText;
import designpatterns.behavioral.command.after.MacroCommand;
import designpatterns.behavioral.command.before.Editor;
import designpatterns.behavioral.command.modern.Edit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Demo do Command com um editor de texto em 5 cenários.
 * Acompanhe a saída junto com docs/behavioral/04-command.html.
 */
public class CommandDemo {

    private static long snapshotChars;

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_undoRedo();
        scenario3_merge();
        scenario4_macro();
        scenario5_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: undo guardando cópias do documento inteiro");
        Editor ed = new Editor();
        ed.type("x".repeat(10_000));                     // documento de 10 KB
        for (int i = 0; i < 1_000; i++) ed.type("a");    // 1.000 teclas
        snapshotChars = ed.undoMemoryChars();
        say("Documento: %,d caracteres.  Guardado só para undo: %,d caracteres (~%,d MB, 1 byte por caractere)",
                ed.doc().length(), snapshotChars, snapshotChars / 1024 / 1024);
        ed.undo();
        say("Undo funciona, mas: sem redo, sem macro, e cada Ctrl+Z desfaz uma letra.");
    }

    static void scenario2_undoRedo() {
        title("Cenário 2 — Depois: cada operação é um objeto com execute() e undo()");
        Document doc = new Document();
        History h = new History(100);
        h.execute(new InsertText(doc, 0, "Olá mundo"));
        h.execute(new InsertText(doc, 4, "lindo "));
        h.execute(new DeleteText(doc, 0, 4));
        say("depois de 3 comandos:   %-20s undo=%s", doc, h.undoLabels());
        h.undo();
        say("undo:                   %-20s redo=%s", doc, h.redoLabels());
        h.undo();
        say("undo:                   %s", doc);
        h.redo();
        say("redo:                   %s", doc);

        section("Ação nova depois de um undo descarta o redo");
        h.undo();
        h.execute(new InsertText(doc, doc.length(), "!"));
        say("undo + digitar \"!\":    %-20s redo=%s", doc, h.redoLabels());

        section("Memória: o mesmo teste do cenário 1");
        Document big = new Document();
        History hb = new History(10_000);
        hb.execute(new InsertText(big, 0, "x".repeat(10_000)));
        for (int i = 0; i < 1_000; i++) hb.execute(new InsertText(big, big.length(), "a"));
        say("Guardado para undo: %,d caracteres (só os deltas), contra %,d dos snapshots.", big.length(), snapshotChars);
    }

    static void scenario3_merge() {
        title("Cenário 3 — Ctrl+Z desfaz a palavra, não a letra (mergeWith)");
        Document doc = new Document();
        History h = new History(100);
        for (char c : "Olá mundo".toCharArray()) h.execute(new InsertText(doc, doc.length(), String.valueOf(c)));
        say("9 teclas → pilha de undo: %s", h.undoLabels());
        h.undo();
        say("undo: %s", doc);
        h.undo();
        say("undo: %s", doc);
        say("A regra de agrupamento (para no espaço) mora no próprio comando.");
    }

    static void scenario4_macro() {
        title("Cenário 4 — Substituir tudo: vários comandos, um undo (MacroCommand)");
        Document doc = new Document();
        History h = new History(100);
        h.execute(new InsertText(doc, 0, "gato preto, gato branco, gato"));
        h.seal();
        say("antes:   %s", doc);
        h.execute(replaceAll(doc, "gato", "cão"));
        say("depois:  %s   undo=%s", doc, h.undoLabels().getFirst());
        h.undo();
        say("1 undo:  %s", doc);
    }

    static void scenario5_modern() {
        title("Cenário 5 — Moderno: comando como dado (records selados + log)");
        var ed = new designpatterns.behavioral.command.modern.Editor();
        ed.perform(new Edit.Insert(0, "Olá mundo"));
        ed.perform(new Edit.Insert(9, "!"));
        ed.perform(new Edit.Delete(0, "Olá "));
        ed.undo();
        say("texto: \"%s\"", ed.text());
        List<String> wire = ed.log().stream().map(Edit::encode).toList();
        say("log serializado (o que iria para disco ou para a rede): %s", wire);

        var replica = new designpatterns.behavioral.command.modern.Editor();
        wire.stream().map(Edit::decode).forEach(replica::perform);
        say("outra máquina reaplica o log: \"%s\"  iguais? %s", replica.text(), replica.text().equals(ed.text()));

        section("O inverso é uma função pura, e o Delete leva o que apagou");
        try {
            designpatterns.behavioral.command.modern.Editor.apply("Olá mundo", new Edit.Delete(0, "Oi"));
        } catch (IllegalStateException e) {
            say("aplicar Delete(0, \"Oi\") em \"Olá mundo\": %s", e.getMessage());
            say("Carregar o texto apagado permite detectar conflito em vez de apagar a coisa errada.");
        }
    }

    /** Monta um macro com um Delete + Insert para cada ocorrência, da direita para a esquerda. */
    static MacroCommand replaceAll(Document doc, String find, String replacement) {
        List<Integer> positions = new ArrayList<>();
        Matcher m = Pattern.compile(Pattern.quote(find)).matcher(doc.text());
        while (m.find()) positions.add(m.start());
        List<designpatterns.behavioral.command.after.Command> steps = new ArrayList<>();
        for (int i = positions.size() - 1; i >= 0; i--) {      // de trás para frente: posições não se deslocam
            int pos = positions.get(i);
            steps.add(new DeleteText(doc, pos, find.length()));
            steps.add(new InsertText(doc, pos, replacement));
        }
        return new MacroCommand("Substituir \"" + find + "\" por \"" + replacement + "\"", steps);
    }
}
