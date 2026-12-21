package designpatterns.architecture.pipes.after;

import designpatterns.architecture.pipes.Catalog;
import designpatterns.architecture.pipes.FreightService;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Os filtros do importador. Cada um faz uma coisa e pode ser testado sozinho. */
public final class Filters {

    private Filters() {
    }

    /** texto → campos. Recusa linha com número errado de campos. */
    public static final class ParseLine implements Filter<String, RawOrder> {
        public String name() { return "separar campos"; }

        public RawOrder process(String line, Context ctx) {
            String[] f = line.split(";", -1);
            if (f.length != 5) {
                return ctx.reject("linha truncada: " + f.length + " de 5 campos");
            }
            return new RawOrder(f[0], f[1], f[2], f[3], f[4]);
        }
    }

    /** Confere SKU, quantidade, valor e CEP, sem mudar nada. */
    public static final class Validate implements Filter<RawOrder, RawOrder> {
        private final Catalog catalog;

        public Validate(Catalog catalog) { this.catalog = catalog; }

        public String name() { return "validar"; }

        public RawOrder process(RawOrder r, Context ctx) {
            if (!catalog.has(r.sku())) return ctx.reject("SKU inexistente: " + r.sku());
            if (!r.qty().matches("[1-9]\\d*")) return ctx.reject("quantidade inválida: " + r.qty());
            if (!r.value().matches("\\d+[.,]\\d{2}")) return ctx.reject("valor inválido: " + r.value());
            if (!r.cep().matches("\\d{5}-?\\d{3}")) return ctx.reject("CEP inválido: " + r.cep());
            return r;
        }
    }

    /** Valor "149,90" ou "149.90" → 14990 centavos (sem double); CEP "01310100" → "01310-100". */
    public static final class Normalize implements Filter<RawOrder, ImportedOrder> {
        public String name() { return "normalizar"; }

        public ImportedOrder process(RawOrder r, Context ctx) {
            long cents = Long.parseLong(r.value().replace(",", "").replace(".", ""));
            String digits = r.cep().replace("-", "");
            return new ImportedOrder(r.id(), r.sku(), Integer.parseInt(r.qty()), cents,
                    digits.substring(0, 5) + "-" + digits.substring(5));
        }
    }

    /** Etapa nova: CEPs de 05500-000 a 05599-999 não são atendidos. Confia no formato garantido por normalizar. */
    public static final class BlockRiskArea implements Filter<ImportedOrder, ImportedOrder> {
        public String name() { return "bloquear área de risco"; }

        public ImportedOrder process(ImportedOrder o, Context ctx) {
            int region = Integer.parseInt(o.cep().substring(0, 5));
            return region >= 5_500 && region <= 5_599 ? ctx.reject("CEP em área de risco: " + o.cep()) : o;
        }
    }

    /** Deixa passar só a primeira linha de cada pedido. Guarda estado: os ids já vistos. */
    public static final class Deduplicate<T> implements Filter<T, T> {
        private final Function<T, String> key;
        private final Map<String, Integer> firstLine = new HashMap<>();

        public Deduplicate(Function<T, String> key) { this.key = key; }

        public String name() { return "deduplicar"; }

        public T process(T item, Context ctx) {
            Integer first = firstLine.putIfAbsent(key.apply(item), ctx.lineNo());
            return first == null ? item : ctx.reject("duplicado da linha " + first);
        }

        public int idsHeld() { return firstLine.size(); }
    }

    /** Chama o serviço de frete: a etapa cara. */
    public static final class QuoteFreight implements Filter<ImportedOrder, PricedOrder> {
        private final FreightService freight;

        public QuoteFreight(FreightService freight) { this.freight = freight; }

        public String name() { return "cotar frete"; }

        public PricedOrder process(ImportedOrder o, Context ctx) {
            return new PricedOrder(o, freight.quoteCents(o.cep(), o.qty()));
        }
    }

    /** Para mostrar a ordem errada: o dedupe depois do frete, já sobre PricedOrder. */
    public static Deduplicate<PricedOrder> dedupePriced() {
        return new Deduplicate<>(p -> p.order().id());
    }

    public static Deduplicate<ImportedOrder> dedupe() {
        return new Deduplicate<>(ImportedOrder::id);
    }
}
