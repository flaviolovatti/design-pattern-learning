package designpatterns.architecture.pipes.after;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Os pipes: encadeia filtros em ordem, com os tipos conferidos pelo compilador
 * ({@code Pipeline<String, A>.then(Filter<A, B>)} vira {@code Pipeline<String, B>}).
 * Puxa um item da fonte, passa por todos os filtros até o destino e só então puxa o próximo,
 * contando quanto entrou, saiu e foi recusado em cada etapa.
 */
public final class Pipeline<I, O> {

    public record StageStats(String name, int in, int out, int dropped) { }

    public record Report(int lines, List<StageStats> stages, Rejects rejects, int written) { }

    private final List<Filter<Object, Object>> filters;

    private Pipeline(List<Filter<Object, Object>> filters) {
        this.filters = filters;
    }

    @SuppressWarnings("unchecked")
    public static <I, O> Pipeline<I, O> of(Filter<I, O> first) {
        List<Filter<Object, Object>> list = new ArrayList<>();
        list.add((Filter<Object, Object>) (Filter<?, ?>) first);
        return new Pipeline<>(list);
    }

    @SuppressWarnings("unchecked")
    public <N> Pipeline<I, N> then(Filter<? super O, N> next) {
        List<Filter<Object, Object>> list = new ArrayList<>(filters);
        list.add((Filter<Object, Object>) (Filter<?, ?>) next);
        return new Pipeline<>(list);
    }

    public List<String> stageNames() {
        return filters.stream().map(Filter::name).toList();
    }

    @SuppressWarnings("unchecked")
    public Report run(Iterator<I> source, Consumer<? super O> sink) {
        Rejects rejects = new Rejects();
        Context ctx = new Context(rejects);
        int[] in = new int[filters.size()];
        int[] out = new int[filters.size()];
        int lines = 0;
        int written = 0;
        while (source.hasNext()) {
            Object item = source.next();
            lines++;
            for (int s = 0; s < filters.size() && item != null; s++) {
                Filter<Object, Object> f = filters.get(s);
                ctx.at(lines, f.name());
                in[s]++;
                item = f.process(item, ctx);
                if (item != null) {
                    out[s]++;
                }
            }
            if (item != null) {
                sink.accept((O) item);
                written++;
            }
        }
        List<StageStats> stats = new ArrayList<>();
        for (int s = 0; s < filters.size(); s++) {
            stats.add(new StageStats(filters.get(s).name(), in[s], out[s], in[s] - out[s]));
        }
        return new Report(lines, stats, rejects, written);
    }
}
