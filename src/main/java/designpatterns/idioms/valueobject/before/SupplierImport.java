package designpatterns.idioms.valueobject.before;

/** Antes: o importador legado lê o preço em reais como double e trunca para centavos. */
public final class SupplierImport {

    private SupplierImport() {
    }

    public static long toCents(String reais) {
        double value = Double.parseDouble(reais);
        return (long) (value * 100);   // 0.29 * 100 = 28.999999999999996
    }
}
