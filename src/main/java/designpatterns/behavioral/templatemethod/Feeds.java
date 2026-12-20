package designpatterns.behavioral.templatemethod;

/**
 * Os arquivos de exemplo, um por fornecedor. Cada um traz de propósito os problemas que o importador
 * precisa tratar: preço negativo ou zero, SKU repetido, espaços sobrando, nome vazio.
 */
public final class Feeds {

    private Feeds() {
    }

    /** CSV com cabeçalho e comentário. A-101 tem preço negativo (erro de digitação) e A-100 vem duas vezes. */
    public static final Feed SUPPLIER_A_CSV = new Feed("Fornecedor A (CSV)", """
            sku;nome;preco
            # atualização de dezembro
            A-100;Cabo USB-C 2 m;29,90
            A-101;Carregador 20W;-89,90
            A-102;Fone Bluetooth;149,00
            A-103;Monitor ultrawide 49 pol;7499,00
            A-100;Cabo USB-C 2 m;29,90
            """);

    /** JSON Lines: um objeto por linha. B-201 tem preço zero, B-200 vem duas vezes, b-202 vem com espaços e em minúsculas. */
    public static final Feed SUPPLIER_B_JSONL = new Feed("Fornecedor B (JSON Lines)", """
            {"sku":"B-200","nome":"Mouse sem fio","preco":59.90}
            {"sku":"B-201","nome":"Teclado mecânico","preco":0}
            {"sku":"B-200","nome":"Mouse sem fio","preco":59.90}
            {"sku":"b-202","nome":"  Webcam   Full HD ","preco":219.00}
            {"sku":"B-203","nome":"Notebook Pro 16","preco":12999.00}
            """);

    /**
     * Arquivo posicional de um ERP antigo: SKU nas colunas 1–8, nome nas 9–38, preço em centavos nas 39–48,
     * com linhas de HEADER e TRAILER. C-302 veio sem nome.
     */
    public static final Feed SUPPLIER_C_FIXED = new Feed("Fornecedor C (posicional)", String.join("\n",
            "HEADER FORNECEDOR C 20261219",
            fixed("C-300", "Hub USB 7 portas", 12_990),
            fixed("C-301", "SSD 1TB NVMe", 39_900),
            fixed("C-302", "", 1_500),
            "TRAILER 000003"));

    /** Monta uma linha no layout posicional (48 colunas). */
    public static String fixed(String sku, String name, long cents) {
        return String.format("%-8s%-30s%010d", sku, name, cents);
    }
}
