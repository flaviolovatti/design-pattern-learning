package designpatterns.creational.factorymethod.before;

import designpatterns.creational.factorymethod.Channel;

/** O mesmo switch de criação, copiado. Alguém adicionou "push" lá e esqueceu aqui. */
public class OrderShippedService {

    public void send(String user, String preferredChannel, String tracking) {
        Channel ch = switch (preferredChannel) {
            case "email" -> new Channel.Email();
            case "sms" -> new Channel.Sms();
            default -> throw new IllegalArgumentException("canal desconhecido: " + preferredChannel);
        };
        ch.deliver(user, "Seu pedido saiu para entrega: " + tracking);
    }
}
