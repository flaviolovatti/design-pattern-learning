package designpatterns.creational.factorymethod.after;

import designpatterns.creational.factorymethod.Channel;

import java.util.ArrayList;
import java.util.List;

/**
 * DEPOIS (GoF): o criador. Tem o algoritmo completo de notificar (validar, formatar, entregar, auditar),
 * mas não sabe qual canal usar. A criação fica num método abstrato, o <b>factory method</b>,
 * que as subclasses implementam.
 *
 * <p>Repare que {@code send} é um Template Method: Factory Method quase sempre aparece
 * como um dos passos de um algoritmo maior da classe base.
 */
public abstract class Notifier {

    public final List<String> audit = new ArrayList<>();

    /** O factory method. */
    protected abstract Channel createChannel();

    /** Gancho opcional: cada canal pode ajustar o texto. */
    protected String format(String text) {
        return text;
    }

    public final void send(String user, String text) {
        if (user == null || user.isBlank()) throw new IllegalArgumentException("destinatário vazio");
        Channel ch = createChannel();
        String body = format(text);
        ch.deliver(user, body);
        audit.add(ch.name() + " → " + user + " (" + body.length() + " caracteres)");
    }
}
