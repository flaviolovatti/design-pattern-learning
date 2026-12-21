package designpatterns.architecture.pipes.after;

import designpatterns.architecture.pipes.Catalog;
import designpatterns.architecture.pipes.FreightService;
import designpatterns.architecture.pipes.after.Filters.Normalize;
import designpatterns.architecture.pipes.after.Filters.ParseLine;
import designpatterns.architecture.pipes.after.Filters.QuoteFreight;
import designpatterns.architecture.pipes.after.Filters.Validate;

/** A montagem: a ordem das etapas fica escrita num lugar só, uma linha por etapa. */
public final class Importers {

    private Importers() {
    }

    public static Pipeline<String, PricedOrder> standard(Catalog catalog, FreightService freight) {
        return Pipeline.of(new ParseLine())
                .then(new Validate(catalog))
                .then(new Normalize())
                .then(Filters.dedupe())
                .then(new QuoteFreight(freight));
    }

    /** A etapa nova entra entre normalizar e deduplicar; nenhum outro filtro muda. */
    public static Pipeline<String, PricedOrder> withRiskArea(Catalog catalog, FreightService freight) {
        return Pipeline.of(new ParseLine())
                .then(new Validate(catalog))
                .then(new Normalize())
                .then(new Filters.BlockRiskArea())
                .then(Filters.dedupe())
                .then(new QuoteFreight(freight));
    }

    /** A mesma lista em outra ordem: frete antes do dedupe, como o laço do before fazia. */
    public static Pipeline<String, PricedOrder> freightBeforeDedupe(Catalog catalog, FreightService freight) {
        return Pipeline.of(new ParseLine())
                .then(new Validate(catalog))
                .then(new Normalize())
                .then(new QuoteFreight(freight))
                .then(Filters.dedupePriced());
    }
}
