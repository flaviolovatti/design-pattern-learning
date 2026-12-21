package designpatterns.principles.lsp;

/**
 * Os produtos do exemplo, iguais nas três versões: preço em centavos, peso em gramas e estoque.
 * Cada versão (before, after, modern) monta os seus próprios tipos a partir destes números.
 */
public final class Sample {

    private Sample() {
    }

    public static final String FONE_SKU = "SKU-FONE";
    public static final String FONE = "Fone Bluetooth";
    public static final long FONE_PRICE = 34_990;
    public static final int FONE_GRAMS = 300;
    public static final int FONE_STOCK = 40;

    public static final String EBOOK_SKU = "SKU-EBOOK";
    public static final String EBOOK = "E-book Java Moderno";
    public static final long EBOOK_PRICE = 5_990;

    public static final String VALE_SKU = "SKU-VALE";
    public static final String VALE = "Vale-presente R$ 100";
    public static final long VALE_PRICE = 10_000;
    public static final int VALE_GRAMS = 10;
    public static final int VALE_STOCK = 500;

    public static final String CONSOLE_SKU = "SKU-XR";
    public static final String CONSOLE = "Console XR (pré-venda)";
    public static final long CONSOLE_PRICE = 399_900;
    public static final int CONSOLE_GRAMS = 4_200;
    /** O lote de pré-venda que o fornecedor garante. */
    public static final int CONSOLE_BATCH = 50;

    public static final String GARANTIA_SKU = "SKU-GAR";
    public static final String GARANTIA = "Garantia estendida 12 meses";
    public static final long GARANTIA_PRICE = 19_900;

    /** Clientes que tentam comprar o console no dia da pré-venda. */
    public static final int PREORDER_CUSTOMERS = 63;

    /** Cupom do exemplo, em porcentagem. */
    public static final int COUPON = 10;
}
