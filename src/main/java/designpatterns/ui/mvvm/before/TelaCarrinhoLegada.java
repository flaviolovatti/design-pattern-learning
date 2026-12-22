package designpatterns.ui.mvvm.before;

import static designpatterns.common.Console.brl;

/** Uma tela que guarda estado, calcula, formata e atualiza as duas regiões da interface, tudo no mesmo lugar. */
public final class TelaCarrinhoLegada {

    // <region before>
    private int quantidade = 1;
    private final long preco = 2_500;
    private String cupom = "";
    public String textoTotal = "Total: " + brl(2_500);      // a região principal
    public String textoMini = "1 item · " + brl(2_500);     // o mini-carrinho do cabeçalho

    public void aoMudarQuantidade(int nova) {
        quantidade = nova;
        textoTotal = "Total: " + brl(calcular());
        // esqueceu de atualizar textoMini
    }

    public void aoAplicarCupom(String c) {
        cupom = c;
        textoTotal = "Total: " + brl(calcular());
        textoMini = quantidade + " itens · " + brl(calcular());
    }

    private long calcular() {                                 // a regra de negócio dentro da tela
        long sub = quantidade * preco;
        if (cupom.equals("BEMVINDO")) sub -= sub / 10;
        if (cupom.equals("FRETE5")) sub -= 500;
        return sub;
    }
    // </region>
}
