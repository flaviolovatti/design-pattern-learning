package designpatterns.idioms.adt.before;

/** Um tipo de dado "solto": um campo de texto diz qual variante é, e todo código que a consome decide sozinho o que fazer. */
public final class Taxas {

    private Taxas() {
    }

    /** Um pagamento com um campo "meio" e os campos de todas as variantes misturados. */
    public static final class Pagamento {
        public final String meio;          // "PIX", "CARTAO", "BOLETO"...
        public final long valor;           // centavos
        public final int parcelas;         // só faz sentido para cartão

        public Pagamento(String meio, long valor, int parcelas) {
            this.meio = meio;
            this.valor = valor;
            this.parcelas = parcelas;
        }
    }

    // <region before>
    public static long taxa(Pagamento p) {
        if (p.meio.equals("PIX")) return 0;
        if (p.meio.equals("CARTAO")) return p.valor * (299 + 150L * (p.parcelas - 1)) / 10_000;
        if (p.meio.equals("BOLETO")) return 350;
        return 0;                                  // meio novo? cai aqui e ninguém cobra nada
    }

    public static String descricao(Pagamento p) {
        if (p.meio.equals("PIX")) return "Pix";
        if (p.meio.equals("CARTAO")) return "Cartão em " + p.parcelas + "x";
        if (p.meio.equals("BOLETO")) return "Boleto";
        throw new IllegalStateException("meio desconhecido: " + p.meio);   // só estoura em produção
    }
    // </region>
}
