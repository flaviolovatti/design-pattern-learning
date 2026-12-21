package designpatterns.idioms.nullobject.after;

/**
 * O pattern usado errado: alguém achou que a exceção da região sem transportadora era "mais um null"
 * e trocou por um objeto nulo. O checkout para de reclamar, e o frete do AM passa a custar R$ 0,00.
 */
public final class LenientStore extends Store {

    /** Parece um objeto nulo, mas esconde um erro: não existe transportadora que entregue de graça. */
    static final class NoCarrier implements Carrier {
        @Override public long rateCents() { return 0; }
        @Override public String name() { return "nenhuma"; }
    }

    private static final Carrier NO_CARRIER = new NoCarrier();

    @Override
    public Carrier carrierFor(String region) {
        try {
            return super.carrierFor(region);
        } catch (IllegalStateException e) {
            return NO_CARRIER;   // 💥 o erro some, e o pedido segue com frete zero
        }
    }
}
