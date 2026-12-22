package designpatterns.ui.mvvm.modern;

import static designpatterns.common.Console.brl;

import designpatterns.ui.mvvm.Carrinho;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** MVVM: um estado imutável, observável. Qualquer número de telas se inscreve e todas mostram a mesma coisa. */
public final class CarrinhoViewModel {

    // <region modern>
    public record Estado(int quantidade, String cupom, long subtotal, long desconto, long total, String erro) {
        static Estado de(Carrinho c, String erro) {
            return new Estado(c.quantidade(), c.cupom(), c.subtotal(), c.desconto().orElse(0L), c.total(), erro);
        }
    }

    private final List<Consumer<Estado>> inscritos = new ArrayList<>();
    private Carrinho carrinho = new Carrinho(1, 2_500, "");
    private Estado estado = Estado.de(carrinho, null);

    public void observar(Consumer<Estado> tela) {
        inscritos.add(tela);
        tela.accept(estado);                               // quem entra já recebe o estado atual
    }

    public void mudarQuantidade(int q) {
        carrinho = new Carrinho(q, carrinho.precoUnitario(), carrinho.cupom());
        publicar(null);
    }

    public void aplicarCupom(String c) {
        var novo = new Carrinho(carrinho.quantidade(), carrinho.precoUnitario(), c);
        if (novo.desconto().isEmpty()) {
            publicar("Cupom inválido: " + c);
            return;
        }
        carrinho = novo;
        publicar(null);
    }

    private void publicar(String erro) {
        estado = Estado.de(carrinho, erro);
        inscritos.forEach(t -> t.accept(estado));
    }

    // As telas são funções puras do estado: o mesmo estado sempre produz o mesmo texto.
    public static String principal(Estado e) {
        return "Total: " + brl(e.total()) + (e.desconto() > 0 ? " (desconto " + brl(e.desconto()) + ")" : "") + (e.erro() != null ? " ⚠ " + e.erro() : "");
    }

    public static String mini(Estado e) {
        return e.quantidade() + (e.quantidade() == 1 ? " item · " : " itens · ") + brl(e.total());
    }
    // </region>
}
