package designpatterns.behavioral.interpreter;

import java.util.List;

/** As regras como o marketing escreve no painel de promoções. */
public final class Promotions {

    private Promotions() {
    }

    public record Rule(String name, String source) { }

    public static final Rule FRETE_SP = new Rule("Frete grátis SP", "subtotal >= 300 e uf = \"SP\"");
    /** Intenção: VIP sempre ganha; quem faz a primeira compra ganha a partir de R$ 200. */
    public static final Rule BOAS_VINDAS = new Rule("Boas-vindas e VIP", "vip ou primeira_compra e subtotal >= 200");
    /** Intenção: games com desconto, exceto para AM e RR (o frete lá não fecha a conta). */
    public static final Rule GAMES = new Rule("Games fora do Norte",
            "categorias contém \"games\" e não (uf = \"AM\" ou uf = \"RR\")");
    /** Digitada com a letra O no lugar do zero. */
    public static final Rule ATACADO = new Rule("Leve 3+", "itens >= 3 e subtotal >= 3OO");

    public static final List<Rule> ALL = List.of(FRETE_SP, BOAS_VINDAS, GAMES, ATACADO);
}
