package designpatterns.idioms.adt.modern;

/** Tipos algébricos em Java 21: interface selada + records + switch exaustivo com padrões de registro. */
public final class Pagamentos {

    private Pagamentos() {
    }

    // <region modern>
    public sealed interface Pagamento permits Pix, Cartao, Boleto, Carteira {
        long valor();
    }

    public record Pix(long valor) implements Pagamento {
    }

    public record Cartao(long valor, int parcelas) implements Pagamento {
        public Cartao {
            if (parcelas < 1) throw new IllegalArgumentException("parcelas >= 1");
        }
    }

    public record Boleto(long valor) implements Pagamento {
    }

    public record Carteira(long valor, String apelido) implements Pagamento {
    }

    /** Sem "default": se alguém acrescentar uma variante em "permits", este switch deixa de compilar. */
    public static long taxa(Pagamento p) {
        return switch (p) {
            case Pix x -> 0;
            case Cartao(long v, int n) -> v * (299 + 150L * (n - 1)) / 10_000;
            case Boleto b -> 350;
            case Carteira(long v, String apelido) -> v * 120 / 10_000;
        };
    }

    public static String descricao(Pagamento p) {
        return switch (p) {
            case Pix x -> "Pix";
            case Cartao(var v, var n) when n == 1 -> "Cartão à vista";   // guarda: o mesmo record, outro caso
            case Cartao(var v, var n) -> "Cartão em " + n + "x";
            case Boleto b -> "Boleto";
            case Carteira(var v, var apelido) -> "Carteira " + apelido;
        };
    }
    // </region>
}
