package designpatterns.creational.abstractfactory.after;

import designpatterns.creational.abstractfactory.Products.BlobStorage;
import designpatterns.creational.abstractfactory.Products.MessageQueue;
import designpatterns.creational.abstractfactory.Products.SecretStore;

/**
 * DEPOIS: a fábrica abstrata. Um método de criação por produto da família.
 * Quem recebe uma {@code CloudFactory} só consegue criar peças que combinam entre si,
 * porque todas vêm da mesma fábrica concreta.
 *
 * <p>O custo está no formato: um produto novo (cache, banco) é um método novo aqui
 * e em <em>todas</em> as fábricas concretas.
 */
public interface CloudFactory {

    String name();

    BlobStorage createStorage();

    SecretStore createSecrets();

    /** A fila da família usa o cofre da própria família. A mistura deixa de ser possível. */
    MessageQueue createQueue();
}
