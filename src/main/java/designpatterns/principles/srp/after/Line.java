package designpatterns.principles.srp.after;

/** Uma linha do pedido. Só fatos do checkout: nenhuma regra de equipe nenhuma. */
public record Line(String sku, int qty, long priceCents, long couponCents) {

    /** Preço de tabela da linha, antes do cupom. */
    public long grossCents() {
        return qty * priceCents;
    }

    /** O que o cliente pagou pela linha. É um fato do checkout, não uma política fiscal. */
    public long chargedCents() {
        return grossCents() - couponCents;
    }
}
