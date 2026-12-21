package designpatterns.architecture.servicelayer.modern;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.servicelayer.modern.Cancellations.Cancelled;
import designpatterns.architecture.servicelayer.modern.Cancellations.Forbidden;
import designpatterns.architecture.servicelayer.modern.Cancellations.NotFound;
import designpatterns.architecture.servicelayer.modern.Cancellations.Outcome;
import designpatterns.architecture.servicelayer.modern.Cancellations.Rejected;
import designpatterns.architecture.servicelayer.modern.Cancellations.Unavailable;

/**
 * Os três pontos de entrada só traduzem o resultado. Como Outcome é selado, um caso novo
 * (digamos, PendingApproval) não compila até que os três decidam o que mostrar.
 */
public final class EntryPoints {

    private EntryPoints() {
    }

    /** O app recebe status HTTP. */
    public static String http(Outcome o) {
        return switch (o) {
            case Cancelled c -> "200 estorno " + brl(c.refundedCents());
            case Rejected r -> "409 " + r.reason();
            case Forbidden f -> "403";
            case NotFound n -> "404";
            case Unavailable u -> "503 Retry-After: 30";
        };
    }

    /** O job escreve uma linha de log e decide se tenta de novo na próxima rodada. */
    public static String jobLine(Outcome o) {
        return switch (o) {
            case Cancelled c -> "expirado, " + c.releasedUnits() + " un. liberadas";
            case Rejected r -> "pulado";
            case Forbidden f -> "ERRO de configuração";
            case NotFound n -> "sumiu, ignorado";
            case Unavailable u -> "falhou, retenta";
        };
    }

    /** A CLI do atendimento mostra uma frase. */
    public static String cli(Outcome o) {
        return switch (o) {
            case Cancelled c -> "ok, " + c.releasedUnits() + " un. liberadas";
            case Rejected r -> "recusado";
            case Forbidden f -> "sem permissão";
            case NotFound n -> "não existe";
            case Unavailable u -> "gateway fora, tente já já";
        };
    }
}
