package designpatterns.architecture.dto;

/** Produto do catálogo. Custo e fornecedor são dados internos da loja: o app não deveria ver. */
public final class Product {

    private final String sku;
    private final String name;
    private final long priceCents;
    private final long costCents;
    private final String supplierCode;

    public Product(String sku, String name, long priceCents, long costCents, String supplierCode) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
        this.costCents = costCents;
        this.supplierCode = supplierCode;
    }

    public String sku() { return sku; }
    public String name() { return name; }
    public long priceCents() { return priceCents; }
    public long costCents() { return costCents; }
    public String supplierCode() { return supplierCode; }
}
