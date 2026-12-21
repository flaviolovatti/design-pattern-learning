package designpatterns.idioms.executearound;

import java.util.ArrayList;
import java.util.List;

/** O disco da exportação: conta arquivos abertos e linhas gravadas; pode estar cheio. */
public final class Disk {

    boolean full;
    int openFiles;
    final List<String> written = new ArrayList<>();

    public static Disk withSpace() {
        return new Disk();
    }

    public static Disk full() {
        Disk d = new Disk();
        d.full = true;
        return d;
    }

    public int openFiles() { return openFiles; }
    public int linesWritten() { return written.size(); }
}
