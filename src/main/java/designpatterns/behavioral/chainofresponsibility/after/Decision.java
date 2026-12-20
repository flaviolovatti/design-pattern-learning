package designpatterns.behavioral.chainofresponsibility.after;

/**
 * O que um elo da corrente decidiu.
 *
 * @param kind aprovado, recusado ou sem decisão (o pedido chegou ao fim da corrente)
 * @param by   o elo que decidiu
 * @param note o motivo
 */
public record Decision(Kind kind, String by, String note) {

    public enum Kind { APROVADO, RECUSADO, SEM_DECISAO }

    public static Decision approve(String by, String note) {
        return new Decision(Kind.APROVADO, by, note);
    }

    public static Decision reject(String by, String note) {
        return new Decision(Kind.RECUSADO, by, note);
    }
}
