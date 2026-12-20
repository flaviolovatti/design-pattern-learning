package designpatterns.behavioral.templatemethod;

import java.util.ArrayList;
import java.util.List;

/**
 * O destino da importação: uma tabela sem chave única, como a staging table de muita integração real.
 * O que entrar duplicado fica duplicado; quem garante a qualidade é o importador.
 */
public final class Catalog {

    private final List<Product> rows = new ArrayList<>();

    public void save(Product p) {
        rows.add(p);
    }

    public List<Product> rows() {
        return List.copyOf(rows);
    }

    public long count(String sku) {
        return rows.stream().filter(p -> p.sku().equals(sku)).count();
    }
}
