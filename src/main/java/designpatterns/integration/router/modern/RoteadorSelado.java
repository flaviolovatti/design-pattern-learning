package designpatterns.integration.router.modern;

import java.util.function.Consumer;

/** Quando os tipos de mensagem são conhecidos, um switch exaustivo é o roteador: um tipo novo não compila sem destino. */
public final class RoteadorSelado {

    private RoteadorSelado() {
    }

    // <region modern>
    public sealed interface Pedido {
        String id();

        record Fisico(String id, long valor, String pais) implements Pedido { }

        record Digital(String id, long valor) implements Pedido { }

        record Assinatura(String id, long valor, int meses) implements Pedido { }
    }

    public record Destinos(Consumer<Pedido> logistica, Consumer<Pedido> licencas, Consumer<Pedido> cobrancaRecorrente,
                           Consumer<Pedido> alfandega) { }

    public static String rotear(Pedido p, Destinos d) {
        return switch (p) {
            case Pedido.Fisico f when !f.pais().equals("BR") -> {
                d.alfandega().accept(f);
                yield "alfandega";
            }
            case Pedido.Fisico f -> {
                d.logistica().accept(f);
                yield "logistica";
            }
            case Pedido.Digital x -> {
                d.licencas().accept(x);
                yield "licencas";
            }
            case Pedido.Assinatura a -> {
                d.cobrancaRecorrente().accept(a);
                yield "cobranca-recorrente";
            }
        };
    }
    // </region>
}
