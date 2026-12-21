package designpatterns.architecture.optimisticlock.modern;

/**
 * O mesmo protocolo em HTTP: o GET devolve a versão como ETag; o PUT exige If-Match com ela.
 * Sem If-Match, 428 Precondition Required (o servidor não aceita escrita cega). Versão velha,
 * 412 Precondition Failed com o ETag atual, para o cliente recarregar.
 */
public final class ProductEndpoint {

    public record Response(int status, String etag, String body) { }

    private final Catalog catalog;

    public ProductEndpoint(Catalog catalog) {
        this.catalog = catalog;
    }

    public Response get(String sku) {
        Product p = catalog.find(sku);
        return new Response(200, p.etag(), p.description());
    }

    public Response put(String sku, String ifMatch, Product body) {
        if (ifMatch == null) {
            return new Response(428, null, "envie If-Match com o ETag que você leu");
        }
        long version = Long.parseLong(ifMatch.replace("\"", "").substring(1));
        return switch (catalog.save(body.withVersion(version))) {
            case SaveResult.Saved(Product saved) -> new Response(200, saved.etag(), "gravado");
            case SaveResult.Conflict(Product current, Product yours) ->
                    new Response(412, current.etag(), "você editou " + ifMatch + ", o atual é " + current.etag());
        };
    }
}
