package designpatterns.principles.lsp;

/** Tabela de frete da loja: R$ 15,00 por envio mais R$ 8,00 por quilo começado. Sem peso, sem envio. */
public final class Freight {

    private Freight() {
    }

    public static long cents(int grams) {
        if (grams == 0) {
            return 0;
        }
        return 1_500 + (long) Math.ceil(grams / 1000.0) * 800;
    }
}
