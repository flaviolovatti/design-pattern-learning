package designpatterns.architecture.unitofwork;

import java.util.ArrayList;
import java.util.List;

/** Servidor de e-mail de mentira: guarda o que foi enviado. Um e-mail enviado não volta com ROLLBACK. */
public final class Mailer {

    private final List<String> sent = new ArrayList<>();

    public void send(String to, String subject) {
        sent.add(to + ": " + subject);
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }
}
