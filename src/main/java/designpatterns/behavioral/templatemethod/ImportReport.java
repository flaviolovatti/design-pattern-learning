package designpatterns.behavioral.templatemethod;

import java.util.List;

/**
 * O resultado de uma importação.
 *
 * @param supplier quem mandou o arquivo
 * @param read     linhas de dados lidas (sem cabeçalho, comentários e linhas em branco)
 * @param imported produtos gravados no catálogo
 * @param rejected motivo de cada linha recusada
 */
public record ImportReport(String supplier, int read, int imported, List<String> rejected) {
    public ImportReport {
        rejected = List.copyOf(rejected);
    }
}
