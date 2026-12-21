package designpatterns.principles.isp.after;

import java.util.List;

/** Papel: publicar o catálogo e manter o preço. Todo canal tem. */
public interface CatalogPublisher {

    void publishCatalog(List<String> skus);

    void updatePrice(String sku, long cents);
}
