package designpatterns.architecture.pipes.after;

/**
 * O que o filtro sabe do item que está processando: o número da linha no arquivo,
 * e um jeito de recusá-lo com motivo. A recusa vai para os rejeitados, não vira exceção.
 */
public final class Context {

    private int lineNo;
    private String stage;
    private final Rejects rejects;

    Context(Rejects rejects) {
        this.rejects = rejects;
    }

    /** Para testar um filtro sozinho: os rejeitados ficam no Rejects passado. */
    public static Context forTest(int lineNo, Rejects rejects) {
        Context c = new Context(rejects);
        c.at(lineNo, "teste");
        return c;
    }

    void at(int lineNo, String stage) {
        this.lineNo = lineNo;
        this.stage = stage;
    }

    public int lineNo() {
        return lineNo;
    }

    public <T> T reject(String reason) {
        rejects.add(new Rejects.Reject(lineNo, stage, reason));
        return null;
    }
}
