package designpatterns.principles.dip;

/** Um carrinho no checkout: valor, CEP de destino e peso. */
public record Cart(String id, long totalCents, String cep, int weightGrams) {

    /** R$ 120,00 para São Paulo, 1,2 kg: paga frete. */
    public static final Cart SP_120 = new Cart("C-120", 12_000, "01310-100", 1_200);
    /** R$ 350,00: acima de R$ 299, frete grátis. */
    public static final Cart SP_350 = new Cart("C-350", 35_000, "01310-100", 1_200);
    /** R$ 250,00: abaixo de R$ 299 hoje, acima dos R$ 199 de antigamente. */
    public static final Cart SP_250 = new Cart("C-250", 25_000, "01310-100", 1_200);
}
