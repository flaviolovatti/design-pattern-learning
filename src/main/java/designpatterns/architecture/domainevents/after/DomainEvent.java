package designpatterns.architecture.domainevents.after;

/** Um fato do domínio, com nome no passado. Quem o recebe não pode mudá-lo nem impedi-lo: já aconteceu. */
public interface DomainEvent {

    String orderId();
}
