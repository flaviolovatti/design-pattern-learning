package designpatterns.creational.factorymethod.before;

import designpatterns.creational.factorymethod.Channel;

/**
 * ANTES: quem precisa de um canal faz {@code new} direto, escolhendo por String.
 *
 * <ul>
 *   <li>O mesmo {@code switch} de criação aparece aqui e em {@link OrderShippedService}
 *       (e, num sistema real, em mais uma dúzia de lugares).</li>
 *   <li>O serviço fica preso às classes concretas: não há como o teste trocar o e-mail real
 *       por um falso sem mudar este código. O teste manda e-mail de verdade.</li>
 *   <li>Canal novo (WhatsApp) = editar cada um desses switches.</li>
 * </ul>
 */
public class PasswordResetService {

    public void send(String user, String preferredChannel) {
        Channel ch = switch (preferredChannel) {
            case "email" -> new Channel.Email();
            case "sms" -> new Channel.Sms();
            case "push" -> new Channel.Push();
            default -> throw new IllegalArgumentException("canal desconhecido: " + preferredChannel);
        };
        ch.deliver(user, "Seu código de redefinição é 482913");
    }
}
