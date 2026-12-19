package designpatterns.creational.factorymethod.modern;

import designpatterns.creational.factorymethod.Channel;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * MODERNO (2): a fábrica como mapa de {@link Supplier}. O "factory method" virou uma referência
 * a construtor ({@code Channel.Email::new}). Registrar um canal novo é uma linha, em qualquer lugar,
 * sem herança. É o formato de {@code ServiceLoader}, dos registries de plugins e do Spring
 * (cada bean é, no fundo, um Supplier).
 */
public final class ChannelRegistry {

    private final Map<String, Supplier<? extends Channel>> factories = new TreeMap<>();

    public static ChannelRegistry defaults() {
        return new ChannelRegistry()
                .register("email", Channel.Email::new)
                .register("sms", Channel.Sms::new)
                .register("push", Channel.Push::new);
    }

    public ChannelRegistry register(String id, Supplier<? extends Channel> factory) {
        factories.put(id, factory);
        return this;
    }

    /** O chamador recebe a interface. Qual classe concreta veio, ele não sabe nem precisa saber. */
    public Channel create(String id) {
        Supplier<? extends Channel> f = factories.get(id);
        if (f == null) throw new IllegalArgumentException("canal desconhecido: " + id + " (conhecidos: " + factories.keySet() + ")");
        return f.get();
    }

    public Set<String> ids() {
        return factories.keySet();
    }
}
