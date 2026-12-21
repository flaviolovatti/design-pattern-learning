package designpatterns.idioms.executearound.before;

import designpatterns.idioms.executearound.Disk;
import designpatterns.idioms.executearound.ExportFile;
import designpatterns.idioms.executearound.Sample.Order;

import java.io.IOException;
import java.util.List;

/**
 * Exportação noturna de pedidos para o ERP. O try/finally fecha o arquivo, mas se o close()
 * também lança, a exceção dele substitui a do write: a causa real some do log.
 */
public final class ExportJob {

    private final Disk disk;

    public ExportJob(Disk disk) {
        this.disk = disk;
    }

    public void export(String name, List<Order> orders) throws IOException {
        ExportFile f = ExportFile.open(disk, name);
        try {
            for (Order o : orders) {
                f.write(ExportFile.line(o));
            }
        } finally {
            f.close();
        }
    }
}
