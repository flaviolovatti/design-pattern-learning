package designpatterns.creational.abstractfactory.after;

import designpatterns.creational.abstractfactory.Products.BlobStorage;
import designpatterns.creational.abstractfactory.Products.MessageQueue;

/** O cliente: recebe a fábrica e cria as suas peças. Não sabe em qual nuvem está. */
public class UploadService {

    private final BlobStorage storage;
    private final MessageQueue queue;

    public UploadService(CloudFactory cloud) {
        this.storage = cloud.createStorage();
        this.queue = cloud.createQueue();
    }

    /** Guarda o arquivo e avisa o worker de miniaturas pela fila. */
    public String upload(String name, String content) {
        String url = storage.put(name, content);
        queue.publish("thumbnail:" + url);
        return url;
    }

    public MessageQueue queue() {
        return queue;
    }
}
