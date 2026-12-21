package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Disk;
import designpatterns.idioms.executearound.ExportFile;

import java.io.IOException;

/**
 * Execute Around para o arquivo de exportação: abre, empresta o arquivo e fecha sempre.
 * Se o trabalho e o close() falham, a exceção do trabalho é a que sobe, com a do close() como suprimida.
 */
public final class Exports {

    private Exports() {
    }

    public interface FileWork {
        void write(ExportFile f) throws IOException;
    }

    public static void withExportFile(Disk disk, String name, FileWork work) throws IOException {
        ExportFile f = ExportFile.open(disk, name);
        Throwable primary = null;
        try {
            work.write(f);
        } catch (IOException | RuntimeException | Error e) {
            primary = e;
            throw e;
        } finally {
            if (primary == null) {
                f.close();
            } else {
                try {
                    f.close();
                } catch (IOException closeFailure) {
                    primary.addSuppressed(closeFailure);   // a causa real continua sendo a principal
                }
            }
        }
    }
}
