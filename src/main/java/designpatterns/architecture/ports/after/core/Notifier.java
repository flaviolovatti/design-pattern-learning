package designpatterns.architecture.ports.after.core;

/** Porta de saída: avisar o cliente. Se é e-mail, push ou nada, o núcleo não sabe. */
public interface Notifier {

    void orderConfirmed(String email, String orderId, long totalCents);
}
