package designpatterns.idioms.executearound;

import java.io.Closeable;
import java.io.IOException;

/**
 * Arquivo de exportação de pedidos. As linhas ficam num buffer; o close() descarrega o buffer
 * no disco e é aí que o "disco cheio" aparece, como num BufferedWriter de verdade.
 */
public final class ExportFile implements Closeable {

    private final Disk disk;
    private final String name;
    private int buffered;
    private boolean closed;

    private ExportFile(Disk disk, String name) {
        this.disk = disk;
        this.name = name;
    }

    public static ExportFile open(Disk disk, String name) {
        disk.openFiles++;
        return new ExportFile(disk, name);
    }

    public void write(String line) {
        buffered++;
        disk.written.add(line);
    }

    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        disk.openFiles--;
        if (disk.full) {
            throw new IOException("disco cheio ao descarregar " + buffered + " linhas de " + name);
        }
    }

    /** A linha do CSV; o pedido sem cliente é o defeito plantado nos dados. */
    public static String line(Sample.Order o) {
        if (o.customer() == null) {
            throw new IllegalStateException(o.id() + " sem cliente: o cadastro foi apagado");
        }
        return o.id() + ";" + o.customer() + ";" + o.region() + ";" + o.amountCents();
    }
}
