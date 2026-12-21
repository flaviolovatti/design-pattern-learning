package designpatterns.idioms.nullobject.after;

/** A transportadora de uma região. Aqui não existe objeto nulo de propósito: veja o {@link Store#carrierFor}. */
public interface Carrier {

    long rateCents();

    String name();

    record Table(String region, long rateCents) implements Carrier {
        @Override public String name() { return "tabela " + region; }
    }
}
