package designpatterns.architecture.repository.before;

import designpatterns.architecture.repository.Database;

import java.util.Map;

/** Atendimento: cancela um pedido com um UPDATE direto. */
public final class SupportService {

    private final Database db;

    public SupportService(Database db) {
        this.db = db;
    }

    public String cancel(String orderId) {
        // ninguém lembrou que pedido ENVIADO não pode ser cancelado: essa regra está no checkout, não aqui
        int n = db.update("orders", "id = '" + orderId + "'", r -> r.get("id").equals(orderId),
                Map.of("status", "cancelado"));   // minúsculo: o checkout grava "CANCELADO"
        return n == 1 ? "cancelado" : "pedido não encontrado";
    }

    public void changeAddress(String orderId, String address) {
        db.update("orders", "id = '" + orderId + "'", r -> r.get("id").equals(orderId), Map.of("address", address));
    }
}
