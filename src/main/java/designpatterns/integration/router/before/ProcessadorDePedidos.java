package designpatterns.integration.router.before;

import designpatterns.integration.router.Pedido;

import java.util.ArrayList;
import java.util.List;

/** Quem recebe o pedido conhece cada destino e decide para onde ir. Um tipo novo exige mexer aqui. */
public final class ProcessadorDePedidos {

    public final List<String> logistica = new ArrayList<>();
    public final List<String> licencas = new ArrayList<>();

    // <region before>
    public void processar(Pedido p) {
        if (p.tipo().equals("FISICO")) {
            logistica.add(p.id());
        } else if (p.tipo().equals("DIGITAL")) {
            licencas.add(p.id());
        }
        // ASSINATURA, ou qualquer outro tipo: nenhum ramo, o pedido some sem erro
    }
    // </region>
}
