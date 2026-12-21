package designpatterns.idioms.result.before;

import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.Response;

/**
 * O controller do site: IllegalArgumentException vira 400, e todo o resto cai no catch (Exception),
 * que não sabe distinguir um cartão sem saldo de um banco fora do ar.
 */
public final class CheckoutController {

    private final CheckoutService service;
    private Throwable lastError;
    private int framesToController;

    public CheckoutController(CheckoutService service) {
        this.service = service;
    }

    public Response submit(CheckoutRequest r) {
        int depth = new Throwable().getStackTrace().length;
        lastError = null;
        try {
            String id = service.checkout(r);
            return new Response(201, "pedido " + id + " confirmado");
        } catch (IllegalArgumentException e) {
            record(e, depth);
            return new Response(400, e.getMessage());
        } catch (Exception e) {
            record(e, depth);
            return new Response(500, "Erro inesperado. Tente novamente mais tarde.");
        }
    }

    private void record(Throwable e, int depth) {
        lastError = e;
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        framesToController = root.getStackTrace().length - depth + 1;
    }

    /** A exceção que chegou ao controller na última chamada (para a demo contar). */
    public Throwable lastError() {
        return lastError;
    }

    /** Quantos frames a exceção mais funda copiou entre o throw e este controller. */
    public int framesToController() {
        return framesToController;
    }
}
