package designpatterns.creational.abstractfactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Os produtos abstratos (storage, fila e cofre de segredos) e as três famílias concretas:
 * AWS, GCP e local (em memória, para dev e teste). Compartilhados pelas três versões.
 *
 * <p>O ponto da família: a fila de cada nuvem só aceita a credencial emitida pelo cofre da mesma nuvem.
 * Misturar peças de famílias diferentes compila, sobe, e falha na primeira mensagem.
 */
public final class Products {

    private Products() {
    }

    public interface BlobStorage {
        String put(String key, String content);   // devolve a URL do objeto
        String provider();
    }

    public interface MessageQueue {
        void publish(String message);
        List<String> drain();
        String provider();
    }

    public interface SecretStore {
        String credential(String service);
        String provider();
    }

    /** Chamadas que saíram para uma nuvem de verdade, para a demo mostrar que o teste não saiu da máquina. */
    public static int cloudCalls;

    // ---------- AWS ----------
    public static final class S3 implements BlobStorage {
        private final String region;
        public S3(String region) { this.region = region; }
        public String put(String key, String content) { cloudCalls++; return "s3://uploads-" + region + "/" + key; }
        public String provider() { return "aws"; }
    }

    public static final class Sqs implements MessageQueue {
        private final List<String> messages = new ArrayList<>();
        private final String credential;
        public Sqs(String credential) { this.credential = credential; }
        public void publish(String m) {
            cloudCalls++;
            if (!credential.startsWith("aws-iam:")) throw new IllegalStateException("SQS: AccessDenied (credencial " + kind(credential) + ")");
            messages.add(m);
        }
        public List<String> drain() { List<String> out = List.copyOf(messages); messages.clear(); return out; }
        public String provider() { return "aws"; }
    }

    public static final class AwsSecretsManager implements SecretStore {
        public String credential(String service) { cloudCalls++; return "aws-iam:role/" + service; }
        public String provider() { return "aws"; }
    }

    // ---------- GCP ----------
    public static final class Gcs implements BlobStorage {
        public String put(String key, String content) { cloudCalls++; return "gs://uploads/" + key; }
        public String provider() { return "gcp"; }
    }

    public static final class PubSub implements MessageQueue {
        private final List<String> messages = new ArrayList<>();
        private final String credential;
        public PubSub(String credential) { this.credential = credential; }
        public void publish(String m) {
            cloudCalls++;
            if (!credential.startsWith("gcp-sa:")) throw new IllegalStateException("Pub/Sub: PERMISSION_DENIED (credencial " + kind(credential) + ")");
            messages.add(m);
        }
        public List<String> drain() { List<String> out = List.copyOf(messages); messages.clear(); return out; }
        public String provider() { return "gcp"; }
    }

    public static final class GcpSecretManager implements SecretStore {
        public String credential(String service) { cloudCalls++; return "gcp-sa:" + service + "@proj.iam.gserviceaccount.com"; }
        public String provider() { return "gcp"; }
    }

    // ---------- Local ----------
    public static final class InMemoryStorage implements BlobStorage {
        public final Map<String, String> objects = new HashMap<>();
        public String put(String key, String content) { objects.put(key, content); return "mem://" + key; }
        public String provider() { return "local"; }
    }

    public static final class InMemoryQueue implements MessageQueue {
        private final List<String> messages = new ArrayList<>();
        public void publish(String m) { messages.add(m); }
        public List<String> drain() { List<String> out = List.copyOf(messages); messages.clear(); return out; }
        public String provider() { return "local"; }
    }

    public static final class EnvSecrets implements SecretStore {
        public String credential(String service) { return "local:" + service; }
        public String provider() { return "local"; }
    }

    private static String kind(String credential) {
        return credential.substring(0, credential.indexOf(':')) + ":…";
    }
}
