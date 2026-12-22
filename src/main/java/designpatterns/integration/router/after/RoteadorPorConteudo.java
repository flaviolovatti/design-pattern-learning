package designpatterns.integration.router.after;

import designpatterns.integration.router.Pedido;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Content-Based Router: as regras de roteamento ficam num lugar só, e quem envia não conhece ninguém. */
public final class RoteadorPorConteudo {

    // <region after>
    public record Regra(String nome, Predicate<Pedido> condicao, Consumer<Pedido> destino) { }

    private final List<Regra> regras = new ArrayList<>();
    private final Consumer<Pedido> invalidas;                 // Invalid Message Channel

    public RoteadorPorConteudo(Consumer<Pedido> invalidas) {
        this.invalidas = invalidas;
    }

    public RoteadorPorConteudo quando(String nome, Predicate<Pedido> condicao, Consumer<Pedido> destino) {
        regras.add(new Regra(nome, condicao, destino));
        return this;
    }

    public String rotear(Pedido p) {
        for (Regra r : regras) {
            if (r.condicao().test(p)) {
                r.destino().accept(p);
                return r.nome();
            }
        }
        invalidas.accept(p);                                    // nunca descarta em silêncio
        return "invalidas";
    }
    // </region>
}
