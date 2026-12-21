package designpatterns.architecture.pipes;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * O arquivo de pedidos do marketplace parceiro, gerado de forma determinística: 10.000 linhas
 * {@code pedido;sku;qtd;valor;cep} com defeitos plantados (CEP sem hífen ou com letra, valor com vírgula,
 * linha duplicada, SKU inexistente e uma linha truncada, a 7.312).
 * Conta quantas linhas do arquivo ficaram em memória ao mesmo tempo.
 */
public final class PartnerFile {

    public static final int LINES = 10_000;
    public static final int TRUNCATED_AT = 7_312;

    private final boolean fixed;
    private int peakLinesHeld;

    /** @param fixed true para a versão que o parceiro reenviou, com a linha 7.312 completa */
    public PartnerFile(boolean fixed) {
        this.fixed = fixed;
    }

    public static String line(int i, boolean fixed) {
        if (i % 400 == 17) {
            return line(i - 1, fixed);                       // o parceiro mandou a linha anterior de novo
        }
        String id = String.format("MKT-%05d", i);
        String sku = i % 900 == 11 ? "SKU-999" : "SKU-" + (100 + (i * 7) % 50);
        int qty = 1 + i % 3;
        long cents = 1_990 + (i * 137L) % 20_000;
        String value = (cents / 100) + (i % 4 == 0 ? "," : ".") + String.format("%02d", cents % 100);
        String cep = i % 600 == 5
                ? String.format("05501-%03d", i % 1000)
                : String.format("%05d-%03d", 1_000 + (i * 31) % 98_000, i % 1000);
        if (i % 500 == 0) {
            cep = cep.replace("-", "");                      // CEP sem hífen
        }
        if (i % 700 == 303) {
            cep = cep.substring(0, 2) + "O" + cep.substring(3);  // letra O no lugar do zero
        }
        String full = id + ";" + sku + ";" + qty + ";" + value + ";" + cep;
        if (i == TRUNCATED_AT && !fixed) {
            return full.substring(0, 15);                    // "MKT-07312;SKU-1": a transferência cortou a linha
        }
        return full;
    }

    /** Lê o arquivo inteiro para uma lista, como Files.readAllLines. */
    public List<String> readAll() {
        List<String> all = new ArrayList<>(LINES);
        for (int i = 1; i <= LINES; i++) {
            all.add(line(i, fixed));
        }
        peakLinesHeld = all.size();
        return all;
    }

    /** Lê uma linha por vez, como BufferedReader.readLine: só a linha atual existe em memória. */
    public Iterator<String> open() {
        peakLinesHeld = Math.max(peakLinesHeld, 1);
        return new Iterator<>() {
            int next = 1;

            @Override
            public boolean hasNext() {
                return next <= LINES;
            }

            @Override
            public String next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return line(next++, fixed);
            }
        };
    }

    public int peakLinesHeld() {
        return peakLinesHeld;
    }
}
