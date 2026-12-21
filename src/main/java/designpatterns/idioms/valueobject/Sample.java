package designpatterns.idioms.valueobject;

import java.util.List;
import java.util.Set;

/**
 * Os dados da demo: o carrinho da cliente, a cotação do dólar do dia, os CEPs bloqueados
 * pelo antifraude e o arquivo de preços do fornecedor (em reais, com ponto decimal).
 */
public final class Sample {

    private Sample() {
    }

    /** Cotação do dia usada para converter USD em BRL. */
    public static final String USD_BRL = "5.40";

    /** O antifraude bloqueou este CEP depois de três chargebacks; a lista guarda o formato com hífen. */
    public static final Set<String> BLOCKED_CEPS = Set.of("01310-100");

    /** O mesmo CEP, como chega de três telas diferentes: o app, o site e o atendimento. */
    public static final List<String> CEP_INPUTS = List.of("01310100", "01310-100", " 01310-100");

    /** CEPs que nenhum formato salva. */
    public static final List<String> INVALID_CEPS = List.of("0131-0100", "ABCDE-123", "1310100");

    /** Uma linha do arquivo do fornecedor: SKU e preço em reais como texto. */
    public record SupplierLine(String sku, String reais) { }

    public static final List<SupplierLine> SUPPLIER_FILE = List.of(
            new SupplierLine("PARAFUSO-M3", "0.29"),
            new SupplierLine("CABO-USB-C", "1.15"),
            new SupplierLine("FITA-DUPLA", "4.35"),
            new SupplierLine("HUB-4P", "19.99"),
            new SupplierLine("PELICULA", "9.95"),
            new SupplierLine("SUPORTE", "12.50"));

    /** Cupom de R$ 10,00 a ratear entre os itens, para a nota fiscal mostrar o desconto por item. */
    public static final long COUPON_CENTS = 1_000;

    /** Unidades compradas de cada item do arquivo do fornecedor num mês. */
    public static final int MONTHLY_UNITS = 1_000;
}
