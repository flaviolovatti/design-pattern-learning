package designpatterns.idioms.result.modern;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * Compila em memória um erro novo (CouponExpired) com o switch do controller ainda sem o caso,
 * e devolve o que o javac diz. Precisa de um JDK; numa JRE devolve um aviso.
 */
public final class CompileCheck {

    private CompileCheck() {
    }

    static final String SOURCE = """
            import java.util.List;
            sealed interface CheckoutError permits InvalidInput, OutOfStock, Declined, CouponExpired { }
            record InvalidInput(List<String> problems) implements CheckoutError { }
            record OutOfStock(String sku, int wanted, int available) implements CheckoutError { }
            record Declined(String reason) implements CheckoutError { }
            record CouponExpired(String code) implements CheckoutError { }   // o erro novo
            class Http {
                static int status(CheckoutError e) {
                    return switch (e) {
                        case InvalidInput i -> 422;
                        case OutOfStock o -> 409;
                        case Declined d -> 402;
                    };
                }
            }
            """;

    public static List<String> run() {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) {
            return List.of("(sem javac nesta JVM: rode com um JDK para ver o erro de compilação)");
        }
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///Http.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return SOURCE;
            }
        };
        DiagnosticCollector<JavaFileObject> diags = new DiagnosticCollector<>();
        try {
            Path out = Files.createTempDirectory("result-check");
            javac.getTask(null, null, diags, List.of("-d", out.toString(), "--release", "21"), null, List.of(file)).call();
        } catch (IOException e) {
            return List.of("(não foi possível criar a pasta temporária: " + e.getMessage() + ")");
        }
        return diags.getDiagnostics().stream()
                .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                .map(d -> "Http.java:" + d.getLineNumber() + ": error: " + d.getMessage(Locale.ENGLISH).replaceAll("\\s+", " ").trim())
                .toList();
    }
}
