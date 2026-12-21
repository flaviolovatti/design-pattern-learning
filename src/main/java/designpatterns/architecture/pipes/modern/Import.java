package designpatterns.architecture.pipes.modern;

import designpatterns.architecture.pipes.Catalog;
import designpatterns.architecture.pipes.FreightService;
import designpatterns.architecture.pipes.OrderStore;
import designpatterns.architecture.pipes.PartnerFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Moderno: cada linha vira um {@code Line} selado (Ok ou Rejected) que atravessa todas as etapas.
 * Uma etapa é uma função de Ok para Line; {@code stage(...)} a levanta para Line → Line,
 * deixando passar os Rejected intactos, e {@code Function.andThen} encadeia tudo.
 * Sem null como "descartado" e sem exceção: o tipo diz que a linha pode ter sido recusada.
 */
public final class Import {

    private Import() {
    }

    public sealed interface Line<T> permits Ok, Rejected { }

    public record Ok<T>(int lineNo, T value) implements Line<T> {
        public <R> Line<R> next(R v) { return new Ok<>(lineNo, v); }

        public <R> Line<R> reject(String stage, String reason) { return new Rejected<>(lineNo, stage, reason); }
    }

    public record Rejected<T>(int lineNo, String stage, String reason) implements Line<T> { }

    public record Raw(String id, String sku, String qty, String value, String cep) { }

    public record Order(String id, String sku, int qty, long cents, String cep) { }

    public record Priced(Order order, long freightCents) {
        OrderStore.Row toRow() {
            return new OrderStore.Row(order.id(), order.sku(), order.qty(), order.cents(), order.cep(), freightCents);
        }
    }

    @FunctionalInterface
    public interface Stage<A, B> extends Function<Ok<A>, Line<B>> { }

    /** Levanta uma etapa para Line → Line: Ok passa pela etapa, Rejected segue como está. */
    public static <A, B> Function<Line<A>, Line<B>> stage(Stage<A, B> s) {
        return line -> switch (line) {
            case Ok<A> ok -> s.apply(ok);
            case Rejected<A>(var n, var st, var why) -> new Rejected<>(n, st, why);
        };
    }

    // ---------- as etapas, como lambdas ----------

    static final Stage<String, Raw> PARSE = ok -> {
        String[] f = ok.value().split(";", -1);
        return f.length == 5 ? ok.next(new Raw(f[0], f[1], f[2], f[3], f[4]))
                : ok.reject("separar campos", "linha truncada: " + f.length + " de 5 campos");
    };

    static Stage<Raw, Raw> validate(Catalog catalog) {
        return ok -> {
            Raw r = ok.value();
            if (!catalog.has(r.sku())) return ok.reject("validar", "SKU inexistente: " + r.sku());
            if (!r.qty().matches("[1-9]\\d*")) return ok.reject("validar", "quantidade inválida: " + r.qty());
            if (!r.value().matches("\\d+[.,]\\d{2}")) return ok.reject("validar", "valor inválido: " + r.value());
            if (!r.cep().matches("\\d{5}-?\\d{3}")) return ok.reject("validar", "CEP inválido: " + r.cep());
            return ok.next(r);
        };
    }

    static final Stage<Raw, Order> NORMALIZE = ok -> {
        Raw r = ok.value();
        String d = r.cep().replace("-", "");
        return ok.next(new Order(r.id(), r.sku(), Integer.parseInt(r.qty()),
                Long.parseLong(r.value().replace(",", "").replace(".", "")), d.substring(0, 5) + "-" + d.substring(5)));
    };

    static final Stage<Order, Order> BLOCK_RISK_AREA = ok -> {
        int region = Integer.parseInt(ok.value().cep().substring(0, 5));
        return region >= 5_500 && region <= 5_599
                ? ok.reject("bloquear área de risco", "CEP em área de risco: " + ok.value().cep()) : ok.next(ok.value());
    };

    /** Etapa com estado: um mapa novo por importação. Por isso o stream é sequencial. */
    static Stage<Order, Order> dedupe() {
        Map<String, Integer> first = new HashMap<>();
        return ok -> {
            Integer f = first.putIfAbsent(ok.value().id(), ok.lineNo());
            return f == null ? ok.next(ok.value()) : ok.reject("deduplicar", "duplicado da linha " + f);
        };
    }

    static Stage<Order, Priced> quoteFreight(FreightService freight) {
        return ok -> ok.next(new Priced(ok.value(), freight.quoteCents(ok.value().cep(), ok.value().qty())));
    }

    /** O pipe inteiro: uma composição de funções, na ordem em que é lida. */
    public static Function<Line<String>, Line<Priced>> pipeline(Catalog catalog, FreightService freight) {
        return stage(PARSE)
                .andThen(stage(validate(catalog)))
                .andThen(stage(NORMALIZE))
                .andThen(stage(BLOCK_RISK_AREA))
                .andThen(stage(dedupe()))
                .andThen(stage(quoteFreight(freight)));
    }

    /** A fonte: uma linha por vez, numerada, como Files.lines. */
    public static Stream<Line<String>> lines(boolean fixed) {
        return IntStream.rangeClosed(1, PartnerFile.LINES).mapToObj(i -> new Ok<>(i, PartnerFile.line(i, fixed)));
    }

    public record Summary(int written, List<Rejected<Priced>> rejected, Map<String, Integer> rejectedByStage) { }

    /** Roda o pipe e despacha cada linha pelo tipo: Ok vai para a tabela, Rejected para os rejeitados. */
    public static Summary run(Stream<Line<String>> source, Function<Line<String>, Line<Priced>> pipe, OrderStore store) {
        List<Rejected<Priced>> rejected = new ArrayList<>();
        int[] written = {0};
        source.map(pipe).forEach(line -> {
            switch (line) {
                case Ok<Priced>(var n, var p) -> { store.upsert(p.toRow()); written[0]++; }
                case Rejected<Priced> r -> rejected.add(r);
            }
        });
        Map<String, Integer> byStage = new LinkedHashMap<>();
        rejected.forEach(r -> byStage.merge(r.stage(), 1, Integer::sum));
        return new Summary(written[0], rejected, byStage);
    }
}
