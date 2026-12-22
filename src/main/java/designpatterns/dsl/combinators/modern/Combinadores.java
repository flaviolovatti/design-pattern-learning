package designpatterns.dsl.combinators.modern;

import designpatterns.dsl.combinators.Ast;

import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Parser combinators: cada parser é uma função, e a gramática é montada juntando-as. */
public final class Combinadores {

    private Combinadores() {
    }

    // <region modern>
    public record Passo<T>(T valor, int proximo) { }

    @FunctionalInterface
    public interface Parser<T> {
        Optional<Passo<T>> analisar(String in, int pos);

        default <U> Parser<U> map(Function<T, U> f) {
            return (in, pos) -> analisar(in, pos).map(p -> new Passo<>(f.apply(p.valor()), p.proximo()));
        }

        default Parser<T> ou(Parser<T> outro) {
            return (in, pos) -> analisar(in, pos).or(() -> outro.analisar(in, pos));
        }

        default <U, R> Parser<R> e(Parser<U> depois, java.util.function.BiFunction<T, U, R> junta) {
            return (in, pos) -> analisar(in, pos).flatMap(a -> depois.analisar(in, a.proximo())
                    .map(b -> new Passo<>(junta.apply(a.valor(), b.valor()), b.proximo())));
        }
    }

    static Parser<String> regex(String r) {                  // pula espaços e casa uma expressão regular
        Pattern p = Pattern.compile("\\s*(" + r + ")");
        return (in, pos) -> {
            var m = p.matcher(in).region(pos, in.length());
            return m.lookingAt() ? Optional.of(new Passo<>(m.group(1), m.end())) : Optional.empty();
        };
    }

    static <T> Parser<T> preguica(Supplier<Parser<T>> s) {   // permite a recursão da gramática
        return (in, pos) -> s.get().analisar(in, pos);
    }

    static <T> Parser<T> encadear(Parser<T> p, Parser<BinaryOperator<T>> op) {
        return (in, pos) -> p.analisar(in, pos).map(primeiro -> {
            T acc = primeiro.valor();
            int at = primeiro.proximo();
            while (true) {
                var o = op.analisar(in, at);
                if (o.isEmpty()) break;
                var prox = p.analisar(in, o.get().proximo());
                if (prox.isEmpty()) break;
                acc = o.get().valor().apply(acc, prox.get().valor());
                at = prox.get().proximo();
            }
            return new Passo<>(acc, at);
        });
    }

    public static Parser<Ast> gramatica(boolean comNao) {
        Parser<String> campo = regex("(?!(?:and|or|not)\\b)[A-Za-z_]\\w*");
        Parser<String> operador = regex("[<>=]");
        Parser<Object> valor = regex("\\d+").map(s -> (Object) Long.parseLong(s)).ou(regex("[A-Za-z_]\\w*").map(s -> (Object) s));
        Parser<Ast> comparacao = campo.e(operador, (c, o) -> new String[]{c, o}).e(valor, (co, v) -> (Ast) new Ast.Cmp(co[0], co[1], v));
        Parser<Ast> parenteses = regex("\\(").e(preguica(() -> expr(comNao)), (p, a) -> a).e(regex("\\)"), (a, p) -> a);
        Parser<Ast> fator = parenteses.ou(comparacao);
        if (comNao) fator = regex("not\\b").e(preguica(() -> gramatica(true)), (n, a) -> (Ast) new Ast.Nao(a)).ou(fator);
        return fator;
    }

    private static Parser<Ast> expr(boolean comNao) {
        Parser<Ast> termo = encadear(gramatica(comNao), regex("and\\b").map(x -> (BinaryOperator<Ast>) Ast.E::new));
        return encadear(termo, regex("or\\b").map(x -> (BinaryOperator<Ast>) Ast.Ou::new));
    }

    public static Ast analisar(String texto, boolean comNao) {
        var r = expr(comNao).analisar(texto, 0).orElseThrow(() -> new IllegalArgumentException("não entendi o filtro"));
        if (!texto.substring(r.proximo()).isBlank()) throw new IllegalArgumentException("sobrou \"" + texto.substring(r.proximo()).strip() + "\" na posição " + r.proximo());
        return r.valor();
    }
    // </region>
}
