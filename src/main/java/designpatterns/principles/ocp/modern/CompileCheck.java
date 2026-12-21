package designpatterns.principles.ocp.modern;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * Compila, em memória, uma hierarquia selada com um tipo novo e um switch que não o trata,
 * para mostrar o erro de compilação que substitui o "tipo desconhecido" em produção.
 */
public final class CompileCheck {

    private CompileCheck() {
    }

    public static final String SOURCE = """
            sealed interface Campaign permits Percent, Progressive { }
            record Percent(int pct) implements Campaign { }
            record Progressive(int pct) implements Campaign { }   // o tipo novo
            class Banner {
                static String of(Campaign c) {
                    return switch (c) {
                        case Percent p -> p.pct() + "% off";
                    };
                }
            }
            """;

    /** Devolve "linha N: mensagem" do primeiro erro, ou vazio se compilou (ou se não há compilador). */
    public static Optional<String> firstError() {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) {
            return Optional.of("(sem compilador nesta JVM: rode com um JDK)");
        }
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///Banner.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return SOURCE;
            }
        };
        DiagnosticCollector<JavaFileObject> diags = new DiagnosticCollector<>();
        try {
            Path out = Files.createTempDirectory("ocp-check");
            javac.getTask(null, null, diags, List.of("-proc:none", "-d", out.toString()), null, List.of(file)).call();
        } catch (IOException e) {
            return Optional.of("(não deu para criar a pasta temporária: " + e.getMessage() + ")");
        }
        return diags.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR).findFirst()
                .map(d -> "linha " + d.getLineNumber() + ": " + d.getMessage(Locale.ROOT).replaceAll("\\s+", " "));
    }
}
