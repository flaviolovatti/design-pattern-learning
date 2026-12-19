package designpatterns.creational.factorymethod.after;

import designpatterns.creational.factorymethod.Channel;

/** Os criadores concretos: cada um decide qual produto criar e ajusta o que for específico. */
public final class Notifiers {

    private Notifiers() {
    }

    public static final class EmailNotifier extends Notifier {
        @Override protected Channel createChannel() { return new Channel.Email(); }
    }

    public static final class SmsNotifier extends Notifier {
        @Override protected Channel createChannel() { return new Channel.Sms(); }

        /** SMS tem limite: o criador concreto sabe disso, o algoritmo da base não precisa saber. */
        @Override protected String format(String text) {
            return text.length() <= 160 ? text : text.substring(0, 157) + "...";
        }
    }

    public static final class PushNotifier extends Notifier {
        @Override protected Channel createChannel() { return new Channel.Push(); }
    }

    /** No teste, um criador que devolve o duble. A base, com toda a lógica, roda igual. */
    public static final class TestNotifier extends Notifier {
        public final Channel.Fake fake = new Channel.Fake();
        @Override protected Channel createChannel() { return fake; }
    }
}
