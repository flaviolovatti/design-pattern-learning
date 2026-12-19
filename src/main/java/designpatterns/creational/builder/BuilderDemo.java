package designpatterns.creational.builder;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.creational.builder.after.HttpRequestSpec;
import designpatterns.creational.builder.before.Request;
import designpatterns.creational.builder.before.RequestBean;
import designpatterns.creational.builder.modern.StepBuilder;

import java.time.Duration;
import java.util.Locale;

/**
 * Demo do Builder com a montagem de uma requisição HTTP em 4 cenários.
 * Acompanhe a saída junto com docs/creational/08-builder.html.
 */
public class BuilderDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_builder();
        scenario3_validation();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: construtores telescópicos e JavaBeans");
        Request r = new Request("https://api.pagamentos/charge", "POST", 3, 30);
        say("new Request(url, \"POST\", 3, 30)  → %s", r);
        say("  A intenção era timeout 30 s e 3 retries. Os dois são int: a troca compilou.");
        say("  Resultado: timeout de 3 s e 30 tentativas de cobrança sem chave de idempotência.");

        section("JavaBean: o modelo compartilhado que vaza");
        RequestBean template = new RequestBean();
        template.setUrl("https://api.loja/produtos");
        RequestBean adminCall = template;                 // "reaproveita o modelo"
        adminCall.addHeader("Authorization", "Bearer admin-token");
        say("Chamada pública depois que o admin usou o mesmo modelo: %s", template.send());
        say("  O token de admin foi junto. Objeto mutável e compartilhado.");

        section("JavaBean: o objeto pela metade");
        RequestBean half = new RequestBean();
        half.setMethod("GET");
        half.setBody("{\"q\":1}");                        // GET com corpo, ninguém reclamou
        try {
            half.send();
        } catch (NullPointerException e) {
            say("  send() sem setUrl(): 💥 NullPointerException, longe de onde o erro foi cometido.");
        }
    }

    static void scenario2_builder() {
        title("Cenário 2 — Depois: builder com nomes, padrões e produto imutável");
        HttpRequestSpec charge = HttpRequestSpec.builder("https://api.pagamentos/charge")
                .method("POST")
                .timeout(Duration.ofSeconds(30))
                .retries(3)
                .header("Idempotency-Key", "pedido-1001")
                .json("{\"valor\":25900}")
                .build();
        say("%s", charge);
        say("  Cada valor tem nome na chamada. Trocar timeout e retries passa a ser visível na leitura.");

        HttpRequestSpec simple = HttpRequestSpec.builder("https://api.loja/produtos").build();
        say("Só o obrigatório: %s   (o resto veio dos padrões)", simple);

        section("toBuilder(): derivar sem compartilhar");
        HttpRequestSpec admin = simple.toBuilder().header("Authorization", "Bearer admin-token").build();
        say("admin:    %s", admin);
        say("original: %s   (intacto)", simple);
        try {
            simple.headers().put("X", "y");
        } catch (UnsupportedOperationException e) {
            say("simple.headers().put(...): UnsupportedOperationException. O produto não muda depois de pronto.");
        }
    }

    static void scenario3_validation() {
        title("Cenário 3 — build() é o único lugar onde o objeto inteiro pode ser validado");
        String[][] cases = {
                {"GET com corpo", "GET", "{}", "0", ""},
                {"POST com retry e sem chave", "POST", "{}", "3", ""},
                {"POST com retry e com chave", "POST", "{}", "3", "k-1"},
                {"retries = 9", "PUT", "{}", "9", ""},
        };
        for (String[] c : cases) {
            try {
                var b = HttpRequestSpec.builder("https://api.x/y").method(c[1]).json(c[2]).retries(Integer.parseInt(c[3]));
                if (!c[4].isEmpty()) b.header("Idempotency-Key", c[4]);
                say("  %-30s ✓ %s", c[0], b.build());
            } catch (IllegalStateException e) {
                say("  %-30s ✗ %s", c[0], e.getMessage());
            }
        }
        say("A regra \"POST + retry exige chave\" cruza três campos. Nenhum setter isolado consegue verificá-la.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: record com withers e step builder tipado");
        var base = designpatterns.creational.builder.modern.Request.get("https://api.loja/produtos");
        var slow = base.withTimeout(Duration.ofSeconds(60)).withRetries(2);
        say("record:  %s", base);
        say("wither:  %s", slow);
        say("  Bom até uns 4 campos. Depois disso, new Request(url, m, h, t, r) volta a ser posicional.");

        section("Step builder: a regra virou tipo");
        StepBuilder.Spec ok = StepBuilder.to("https://api.pagamentos/charge")
                .postWithRetry("pedido-1001", 3)
                .json("{\"valor\":25900}")
                .timeout(Duration.ofSeconds(30))
                .build();
        say("%s", ok);
        say("  StepBuilder.to(url).get().json(...)    → não compila: o passo depois de get() não tem json()");
        say("  StepBuilder.to(url).build()            → não compila: build() só existe depois do método");
        say("  POST com retry sem chave               → não existe: postWithRetry() pede a chave como argumento");

        section("No JDK");
        var jdk = java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.loja/produtos"))
                .timeout(Duration.ofSeconds(10)).header("Accept", "application/json").GET().build();
        say("java.net.http.HttpRequest.newBuilder(...)...build() → %s %s", jdk.method(), jdk.uri());
        say("Também: StringBuilder, Stream.builder(), Locale.Builder, ProcessBuilder.");
    }
}
