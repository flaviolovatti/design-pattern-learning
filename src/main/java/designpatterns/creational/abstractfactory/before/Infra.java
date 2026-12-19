package designpatterns.creational.abstractfactory.before;

import designpatterns.creational.abstractfactory.Products;
import designpatterns.creational.abstractfactory.Products.BlobStorage;
import designpatterns.creational.abstractfactory.Products.MessageQueue;
import designpatterns.creational.abstractfactory.Products.SecretStore;

import java.util.Map;

/**
 * ANTES: cada peça de infraestrutura é escolhida por uma chave de configuração própria.
 *
 * <ul>
 *   <li>Nada impede {@code storage=aws, queue=gcp, secrets=aws}: alguém migrou a fila e esqueceu o cofre.
 *       Compila, sobe, e a fila recusa a credencial na primeira mensagem.</li>
 *   <li>Três ifs sobre "qual nuvem", e cada produto novo (cache, banco) traz mais um.</li>
 *   <li>O teste precisa lembrar de setar três chaves para "local"; esquecer uma fala com a nuvem.</li>
 * </ul>
 */
public class Infra {

    private final Map<String, String> config;

    public Infra(Map<String, String> config) {
        this.config = config;
    }

    public BlobStorage storage() {
        String c = config.getOrDefault("storage", "aws");
        if (c.equals("aws")) return new Products.S3("sa-east-1");
        if (c.equals("gcp")) return new Products.Gcs();
        return new Products.InMemoryStorage();
    }

    public SecretStore secrets() {
        String c = config.getOrDefault("secrets", "aws");
        if (c.equals("aws")) return new Products.AwsSecretsManager();
        if (c.equals("gcp")) return new Products.GcpSecretManager();
        return new Products.EnvSecrets();
    }

    public MessageQueue queue() {
        String c = config.getOrDefault("queue", "aws");
        String cred = secrets().credential("uploads");
        if (c.equals("aws")) return new Products.Sqs(cred);
        if (c.equals("gcp")) return new Products.PubSub(cred);
        return new Products.InMemoryQueue();
    }
}
