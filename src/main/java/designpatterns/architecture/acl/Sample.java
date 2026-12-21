package designpatterns.architecture.acl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dados fixos da demo: 40 pedidos no ERP (000101 a 000140, emitidos de 21/11 a 30/12/2026)
 * e 200 requisições do dia (120 consultas, 40 criações, 40 cancelamentos).
 */
public final class Sample {

    private Sample() {
    }

    public static final LocalDate BASE = LocalDate.of(2026, 11, 20);
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 31);
    public static final DateTimeFormatter DDMMYY = DateTimeFormatter.ofPattern("ddMMyy");

    private static final String[] NAMES = {"Ana Souza", "Bruno Lima", "Carla Dias", "Davi Rocha",
            "Elisa Prado", "Fábio Reis", "Gabi Nunes", "Hugo Melo"};
    private static final String[] STREETS = {"Rua das Flores", "Av. Paulista", "Rua Augusta", "Rua XV de Novembro", "Av. Atlântica"};
    private static final String[] CEPS = {"01310-100", "01311-000", "01305-000", "80020-310", "22021-001"};

    /** Status do ERP por posição: 16 faturados, 8 digitados, 4 de cada um dos outros. */
    static String code(int i) {
        return switch (i % 10) {
            case 0, 1 -> "01";
            case 3 -> "07";
            case 5 -> "05";
            case 6 -> "06";
            case 7 -> "08";
            default -> "03";
        };
    }

    public static LegacyErp erp() {
        LegacyErp erp = new LegacyErp();
        for (int i = 1; i <= 40; i++) {
            erp.carga(record(i));
        }
        erp.resetCalls();
        return erp;
    }

    static Map<String, String> record(int i) {
        int n = 1 + i % 3;
        long total = 0;
        StringBuilder itens = new StringBuilder();
        for (int j = 1; j <= n; j++) {
            String filial = (i + j) % 2 == 0 ? "SP01" : "RJ02";
            String sku = "SKU" + (100 + (i * 7 + j * 3) % 40);
            int qty = 1 + (i + j) % 2;
            long unit = 990 + (i * j * 6_151L) % 40_000;
            total += qty * unit;
            if (j > 1) {
                itens.append('|');
            }
            itens.append(filial).append('-').append(sku).append(':').append(qty).append(':').append(LegacyErp.valor(unit));
        }
        Map<String, String> r = new LinkedHashMap<>();
        r.put("NUMPED", numped(i));
        r.put("STATUS", code(i));
        r.put("VLRTOT", LegacyErp.valor(total));
        r.put("CLIENTE", NAMES[i % 8] + ";" + STREETS[i % 5] + ", " + (10 + i) + ";" + CEPS[i % 5]);
        r.put("ITENS", itens.toString());
        r.put("DTEMIS", BASE.plusDays(i).format(DDMMYY));
        return r;
    }

    public static String numped(int i) {
        return String.format("%06d", 100 + i);
    }

    /** O que chega na loja num dia: consultas, criações e cancelamentos, de 25 clientes. */
    public enum Feature { CONSULTA, CRIACAO, CANCELAMENTO }

    public record Request(int n, Feature feature, String customer, String orderId, boolean byStore) { }

    public static List<Request> requests() {
        List<Request> out = new ArrayList<>();
        for (int i = 1; i <= 200; i++) {
            int f = i % 10;
            Feature feature = f <= 5 ? Feature.CONSULTA : f <= 7 ? Feature.CRIACAO : Feature.CANCELAMENTO;
            String order = numped(1 + (i * 7) % 40);
            out.add(new Request(i, feature, "cliente-" + (i % 25), order, i % 4 == 1));
        }
        return out;
    }

    /** O pedido que o cliente monta numa criação: nome, rua, CEP e (sku, qtd, centavos). */
    public record NewOrderInput(String name, String street, String cep, List<Object[]> lines) { }

    public static NewOrderInput newOrder(Request r) {
        int i = r.n();
        List<Object[]> lines = new ArrayList<>();
        lines.add(new Object[]{"SKU" + (100 + i % 40), 1 + i % 2, 4_990L + (i * 731L) % 30_000});
        if (i % 3 == 0) {
            lines.add(new Object[]{"SKU" + (100 + (i + 11) % 40), 1, 12_900L});
        }
        return new NewOrderInput(NAMES[i % 8], STREETS[i % 5] + ", " + (100 + i), CEPS[i % 5], lines);
    }
}
