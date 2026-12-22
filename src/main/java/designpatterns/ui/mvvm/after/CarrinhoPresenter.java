package designpatterns.ui.mvvm.after;

import static designpatterns.common.Console.brl;

import designpatterns.ui.mvvm.Carrinho;

/** MVP: o Presenter decide o que mostrar; a Tela é uma interface "burra" que só mostra. Dá para testar sem tela. */
public final class CarrinhoPresenter {

    // <region after>
    public interface Tela {
        void mostrarTotal(String texto);

        void mostrarMini(String texto);

        void mostrarErro(String texto);
    }

    private final Tela tela;
    private Carrinho carrinho = new Carrinho(1, 2_500, "");

    public CarrinhoPresenter(Tela tela) {
        this.tela = tela;
        atualizar();
    }

    public void aoMudarQuantidade(int q) {
        carrinho = new Carrinho(q, carrinho.precoUnitario(), carrinho.cupom());
        atualizar();
    }

    public void aoAplicarCupom(String c) {
        var novo = new Carrinho(carrinho.quantidade(), carrinho.precoUnitario(), c);
        if (novo.desconto().isEmpty()) {
            tela.mostrarErro("Cupom inválido: " + c);
            return;
        }
        carrinho = novo;
        atualizar();
    }

    private void atualizar() {
        tela.mostrarTotal("Total: " + brl(carrinho.total()));
        tela.mostrarMini(carrinho.quantidade() + (carrinho.quantidade() == 1 ? " item · " : " itens · ") + brl(carrinho.total()));
    }
    // </region>
}
