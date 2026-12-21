package designpatterns.architecture.acl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * O ERP legado, de mentira: guarda pedidos como registros de texto, no formato dele.
 * STATUS numérico ("03" faturado, "07" cancelado pelo cliente, "08" cancelado pela loja),
 * VLRTOT com vírgula e ponto de milhar, CLIENTE com nome, rua e CEP num campo só,
 * SKU com o prefixo da filial e DTEMIS em ddMMyy. Conta cada chamada recebida.
 */
public final class LegacyErp {

    private final Map<String, Map<String, String>> pedidos = new LinkedHashMap<>();
    private int calls;
    private int next = 1;
    private boolean on = true;

    /** Devolve uma cópia do registro, ou null se o pedido não existe (o ERP não tem Optional). */
    public Map<String, String> consulta(String numped) {
        hit();
        Map<String, String> p = pedidos.get(numped);
        return p == null ? null : new LinkedHashMap<>(p);
    }

    /** Inclui um pedido em STATUS "01" e devolve o NUMPED gerado. ITENS: "FILIAL-SKU:QTD:VALOR|...". */
    public String inclui(String cliente, String itens, String dtemis) {
        hit();
        String numped = String.format("%06d", 900 + next++);
        long total = 0;
        for (String item : itens.split("\\|")) {
            String[] f = item.split(":");
            total += Integer.parseInt(f[1]) * cents(f[2]);
        }
        Map<String, String> r = new LinkedHashMap<>();
        r.put("NUMPED", numped);
        r.put("STATUS", "01");
        r.put("VLRTOT", valor(total));
        r.put("CLIENTE", cliente);
        r.put("ITENS", itens);
        r.put("DTEMIS", dtemis);
        pedidos.put(numped, r);
        return numped;
    }

    /** Cancela: origem "C" (cliente) grava 07, "L" (loja) grava 08. Responde "OK" ou "ERRO nn - TEXTO". */
    public String cancela(String numped, String origem) {
        hit();
        Map<String, String> p = pedidos.get(numped);
        if (p == null) {
            return "ERRO 02 - PEDIDO INEXISTENTE";
        }
        String st = p.get("STATUS");
        if (st.equals("05") || st.equals("06")) {
            return "ERRO 14 - PEDIDO EM TRANSPORTE OU ENTREGUE";
        }
        if (st.equals("07") || st.equals("08")) {
            return "ERRO 11 - PEDIDO JA CANCELADO";
        }
        p.put("STATUS", origem.equals("L") ? "08" : "07");
        return "OK";
    }

    /** A equipe do ERP muda um status direto na base (como no dia em que inventaram o "09"). */
    public void mudaStatus(String numped, String status) {
        pedidos.get(numped).put("STATUS", status);
    }

    public void carga(Map<String, String> registro) {
        pedidos.put(registro.get("NUMPED"), new LinkedHashMap<>(registro));
    }

    public List<Map<String, String>> todos() {
        hit();
        List<Map<String, String>> out = new ArrayList<>();
        pedidos.values().forEach(p -> out.add(new LinkedHashMap<>(p)));
        return out;
    }

    public void desligar() {
        on = false;
    }

    public int calls() {
        return calls;
    }

    public void resetCalls() {
        calls = 0;
    }

    private void hit() {
        if (!on) {
            throw new IllegalStateException("ERP desligado");
        }
        calls++;
    }

    /** O formato de valor do ERP: 129900 → "1.299,00". */
    public static String valor(long cents) {
        return String.format(Locale.forLanguageTag("pt-BR"), "%,.2f", cents / 100.0);
    }

    /** "1.299,00" → 129900, do jeito certo (o ERP sabe ler o próprio formato). */
    public static long cents(String valor) {
        return Long.parseLong(valor.replace(".", "").replace(",", ""));
    }
}
