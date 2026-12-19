package designpatterns.creational.factorymethod;

/**
 * O produto: um canal capaz de entregar uma mensagem. Compartilhado pelas três versões.
 * As implementações "reais" só registram o envio num contador global, para a demo mostrar
 * quando um teste acabou falando com o mundo de verdade.
 */
public interface Channel {

    String name();

    void deliver(String to, String text);

    /** Quantas mensagens saíram "de verdade" (SMTP, operadora de SMS, push). */
    final class RealWorld {
        public static int sends;

        private RealWorld() {
        }
    }

    final class Email implements Channel {
        public Email() {
            // abrir conexão SMTP, TLS, autenticação... é caro e tem efeito colateral
        }
        public String name() { return "e-mail"; }
        public void deliver(String to, String text) { RealWorld.sends++; }
    }

    final class Sms implements Channel {
        public String name() { return "SMS"; }
        public void deliver(String to, String text) {
            if (text.length() > 160) throw new IllegalArgumentException("SMS acima de 160 caracteres");
            RealWorld.sends++;
        }
    }

    final class Push implements Channel {
        public String name() { return "push"; }
        public void deliver(String to, String text) { RealWorld.sends++; }
    }

    /** Duble de teste: guarda as mensagens em memória. */
    final class Fake implements Channel {
        public final java.util.List<String> sent = new java.util.ArrayList<>();
        public String name() { return "fake"; }
        public void deliver(String to, String text) { sent.add(to + ": " + text); }
    }
}
