package designpatterns.creational.factorymethod.after;

/** Os serviços recebem um {@link Notifier} pronto. Não fazem {@code new} de canal nenhum. */
public class PasswordResetService {

    private final Notifier notifier;

    public PasswordResetService(Notifier notifier) {
        this.notifier = notifier;
    }

    public void send(String user) {
        notifier.send(user, "Seu código de redefinição é 482913");
    }
}
