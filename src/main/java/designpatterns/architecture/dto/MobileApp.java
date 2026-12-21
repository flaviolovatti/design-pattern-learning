package designpatterns.architecture.dto;

import static designpatterns.common.Console.brl;

import java.util.Map;

/**
 * O app da loja, que não vê Java nenhum: só lê chaves do JSON que recebe.
 * Se uma chave some ou muda de nome, a tela mostra "—" (ou, num app de verdade, quebra).
 */
public final class MobileApp {

    private MobileApp() {
    }

    /** Uma linha da tela "meus pedidos", lendo as chaves placedAt, status e totalCents. */
    public static String listLine(Map<?, ?> json, String tracking) {
        Object total = json.get("totalCents");
        return json.get("id") + " · " + show(json.get("placedAt")) + " · " + show(json.get("status")) + " · "
                + (total instanceof Number n ? brl(n.longValue()) : "—")
                + (tracking == null ? "" : " · " + tracking);
    }

    public static boolean broken(Map<?, ?> json) {
        return json.get("placedAt") == null || json.get("status") == null;
    }

    private static String show(Object v) {
        return v == null ? "—" : String.valueOf(v);
    }
}
