package designpatterns.idioms.adt.after;

/** A solução clássica (Visitor): cada variante é uma classe e cada operação é um visitante com um método por variante. */
public final class PagamentoVisitor {

    private PagamentoVisitor() {
    }

    // <region after>
    public interface Visitante<R> {
        R pix(Pix p);

        R cartao(Cartao c);

        R boleto(Boleto b);
        // acrescentar "Carteira" aqui quebra a compilação de todos os visitantes: o esquecimento vira erro de build
    }

    public interface Pagamento {
        long valor();

        <R> R aceitar(Visitante<R> v);
    }

    public record Pix(long valor) implements Pagamento {
        public <R> R aceitar(Visitante<R> v) {
            return v.pix(this);
        }
    }

    public record Cartao(long valor, int parcelas) implements Pagamento {
        public <R> R aceitar(Visitante<R> v) {
            return v.cartao(this);
        }
    }

    public record Boleto(long valor) implements Pagamento {
        public <R> R aceitar(Visitante<R> v) {
            return v.boleto(this);
        }
    }

    public static final Visitante<Long> TAXA = new Visitante<>() {
        public Long pix(Pix p) {
            return 0L;
        }

        public Long cartao(Cartao c) {
            return c.valor() * (299 + 150L * (c.parcelas() - 1)) / 10_000;
        }

        public Long boleto(Boleto b) {
            return 350L;
        }
    };
    // </region>
}
