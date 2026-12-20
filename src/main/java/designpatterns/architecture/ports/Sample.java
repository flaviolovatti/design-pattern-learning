package designpatterns.architecture.ports;

import java.util.List;
import java.util.Map;

/** As entradas dos cenários: dois formulários do site e o CSV de pedidos B2B. */
public final class Sample {

    private Sample() {
    }

    public static Map<String, String> form(String customer, String items, String token) {
        return Map.of("customer", customer, "email", customer + "@email.com", "items", items, "token", token);
    }

    public static final Map<String, String> ANA = form("ana", "FONE:1,CAPA:1", "tok_ok");
    public static final Map<String, String> BRUNO = form("bruno", "CANECA:2", "tok_ok");

    /** cliente;e-mail;sku:quantidade;token. Um formato que o site nunca viu. */
    public static final List<String> B2B_CSV = List.of(
            "loja-norte;compras@norte.com;FONE:2;tok_ok",
            "loja-sul;compras@sul.com;CANECA:3;tok_recusado",
            "loja-leste;compras@leste.com;CAPA:4;tok_ok");
}
