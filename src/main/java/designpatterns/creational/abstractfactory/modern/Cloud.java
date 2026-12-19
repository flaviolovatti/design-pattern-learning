package designpatterns.creational.abstractfactory.modern;

import designpatterns.creational.abstractfactory.Products;
import designpatterns.creational.abstractfactory.Products.BlobStorage;
import designpatterns.creational.abstractfactory.Products.MessageQueue;
import designpatterns.creational.abstractfactory.Products.SecretStore;

/**
 * MODERNO: a configuração como tipo selado e a família como um record montado de uma vez.
 *
 * <p>Em vez de uma hierarquia de fábricas com um método por produto, um {@code switch} exaustivo
 * monta o conjunto inteiro. Ganha-se:
 * <ul>
 *   <li>a família é um valor imutável ({@link Infra}): não há como trocar só uma peça depois;</li>
 *   <li>uma nuvem nova na hierarquia selada quebra a compilação até ser tratada;</li>
 *   <li>configuração específica (região) mora no record da nuvem, validada no construtor.</li>
 * </ul>
 * Perde-se a extensão por terceiros: com {@code sealed}, ninguém de fora adiciona uma nuvem.
 * Para plugins, a fábrica abstrata clássica (ou um ServiceLoader de fábricas) continua sendo o caminho.
 */
public sealed interface Cloud {

    record Aws(String region) implements Cloud {
        public Aws {
            if (!region.matches("[a-z]{2}-[a-z]+-\\d")) throw new IllegalArgumentException("região AWS inválida: " + region);
        }
    }

    record Gcp(String project) implements Cloud { }

    record Local() implements Cloud { }

    /** A família inteira, como um valor. */
    record Infra(String name, BlobStorage storage, SecretStore secrets, MessageQueue queue) { }

    static Infra build(Cloud cloud) {
        return switch (cloud) {
            case Aws(String region) -> {
                SecretStore s = new Products.AwsSecretsManager();
                yield new Infra("AWS " + region, new Products.S3(region), s, new Products.Sqs(s.credential("uploads")));
            }
            case Gcp(String project) -> {
                SecretStore s = new Products.GcpSecretManager();
                yield new Infra("GCP " + project, new Products.Gcs(), s, new Products.PubSub(s.credential("uploads")));
            }
            case Local() -> new Infra("local", new Products.InMemoryStorage(), new Products.EnvSecrets(), new Products.InMemoryQueue());
        };
    }

    /** Lê a configuração uma vez e devolve o tipo certo. */
    static Cloud parse(String spec) {
        String[] p = spec.split(":", 2);
        return switch (p[0]) {
            case "aws" -> new Aws(p.length > 1 ? p[1] : "sa-east-1");
            case "gcp" -> new Gcp(p.length > 1 ? p[1] : "default");
            case "local" -> new Local();
            default -> throw new IllegalArgumentException("nuvem desconhecida: " + p[0]);
        };
    }
}
