package designpatterns.principles.srp;

import java.util.ArrayList;
import java.util.List;

/** Um servidor de e-mail de mentira: guarda o que seria enviado. */
public final class MailServer {

    public record Mail(String to, String subject, String body) { }

    private final List<Mail> sent = new ArrayList<>();

    public void send(String to, String subject, String body) {
        sent.add(new Mail(to, subject, body));
    }

    public List<Mail> sent() {
        return List.copyOf(sent);
    }
}
