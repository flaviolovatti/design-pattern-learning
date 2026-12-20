package designpatterns.architecture.ports;

import java.util.ArrayList;
import java.util.List;

/** O servidor SMTP de verdade: o que entra aqui chega na caixa de alguém. */
public final class MailServer {

    private final List<String> sent = new ArrayList<>();

    public void send(String to, String subject) {
        sent.add(to + " · " + subject);
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }
}
