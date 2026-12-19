package designpatterns.creational.abstractfactory.after;

import designpatterns.creational.abstractfactory.Products;
import designpatterns.creational.abstractfactory.Products.BlobStorage;
import designpatterns.creational.abstractfactory.Products.MessageQueue;
import designpatterns.creational.abstractfactory.Products.SecretStore;

/** As fábricas concretas: uma por família. */
public final class Clouds {

    private Clouds() {
    }

    public static final class Aws implements CloudFactory {
        private final String region;
        public Aws(String region) { this.region = region; }
        public String name() { return "AWS " + region; }
        public BlobStorage createStorage() { return new Products.S3(region); }
        public SecretStore createSecrets() { return new Products.AwsSecretsManager(); }
        public MessageQueue createQueue() { return new Products.Sqs(createSecrets().credential("uploads")); }
    }

    public static final class Gcp implements CloudFactory {
        public String name() { return "GCP"; }
        public BlobStorage createStorage() { return new Products.Gcs(); }
        public SecretStore createSecrets() { return new Products.GcpSecretManager(); }
        public MessageQueue createQueue() { return new Products.PubSub(createSecrets().credential("uploads")); }
    }

    public static final class Local implements CloudFactory {
        public String name() { return "local (memória)"; }
        public BlobStorage createStorage() { return new Products.InMemoryStorage(); }
        public SecretStore createSecrets() { return new Products.EnvSecrets(); }
        public MessageQueue createQueue() { return new Products.InMemoryQueue(); }
    }

    /** A única decisão "qual nuvem" do sistema inteiro: um ponto só, na inicialização. */
    public static CloudFactory fromConfig(String cloud) {
        return switch (cloud) {
            case "aws" -> new Aws("sa-east-1");
            case "gcp" -> new Gcp();
            case "local" -> new Local();
            default -> throw new IllegalArgumentException("nuvem desconhecida: " + cloud);
        };
    }
}
