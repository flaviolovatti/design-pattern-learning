package designpatterns.architecture.outbox;

/** Uma mensagem no broker: id único, tipo, o agregado a que se refere e o corpo. */
public record Message(String id, String type, String aggregateId, String payload) { }
