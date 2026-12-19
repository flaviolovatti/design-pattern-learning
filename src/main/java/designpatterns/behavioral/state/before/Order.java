package designpatterns.behavioral.state.before;

import java.util.ArrayList;
import java.util.List;

/**
 * ANTES: o estado é um enum, e cada método testa o estado com ifs.
 *
 * <ul>
 *   <li>A regra "o que pode acontecer em cada estado" está espalhada por quatro métodos.
 *       Para entender o estado PAGO é preciso ler o arquivo todo.</li>
 *   <li>Cada estado novo (ex.: EM_SEPARACAO) exige revisar todos os ifs. Basta esquecer um.</li>
 *   <li>Campos que só fazem sentido em alguns estados ({@code trackingCode}) existem sempre,
 *       e são null no resto do tempo.</li>
 * </ul>
 * O bug deste arquivo é real e comum: {@link #cancel} esqueceu o caso ENVIADO.
 */
public class Order {

    public enum Status { NOVO, PAGO, ENVIADO, ENTREGUE, CANCELADO }

    private Status status = Status.NOVO;
    private String paymentId;
    private String trackingCode;           // null até ser enviado
    public final List<String> effects = new ArrayList<>();

    public void pay(String paymentId) {
        if (status != Status.NOVO) throw new IllegalStateException("não dá para pagar um pedido " + status);
        this.paymentId = paymentId;
        status = Status.PAGO;
        effects.add("pagamento " + paymentId + " capturado");
    }

    public void ship(String trackingCode) {
        if (status != Status.PAGO) throw new IllegalStateException("não dá para enviar um pedido " + status);
        this.trackingCode = trackingCode;
        status = Status.ENVIADO;
        effects.add("etiqueta " + trackingCode + " gerada");
    }

    public void deliver() {
        if (status != Status.ENVIADO) throw new IllegalStateException("não dá para entregar um pedido " + status);
        status = Status.ENTREGUE;
        effects.add("entrega confirmada");
    }

    public void cancel(String reason) {
        if (status == Status.ENTREGUE || status == Status.CANCELADO) {
            throw new IllegalStateException("não dá para cancelar um pedido " + status);
        }
        // BUG: ENVIADO passou pelo if. O pedido está no caminhão e o dinheiro volta.
        if (status == Status.PAGO || status == Status.ENVIADO) {
            effects.add("estorno de " + paymentId);
        }
        status = Status.CANCELADO;
        effects.add("cancelado: " + reason);
    }

    public Status status() {
        return status;
    }

    public String trackingCode() {
        return trackingCode;
    }
}
