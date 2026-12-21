package designpatterns.principles.dip.after.testing;

import designpatterns.principles.dip.after.domain.ShippingQuotes;

/** Cotação falsa para testes: instantânea, com preço fixo, e cai quando o teste manda. */
public final class FakeQuotes implements ShippingQuotes {

    private final long cents;
    private boolean down;
    private int calls;

    public FakeQuotes(long cents) {
        this.cents = cents;
    }

    public FakeQuotes down() {
        down = true;
        return this;
    }

    @Override
    public long quoteCents(String cep, int weightGrams) {
        calls++;
        if (down) {
            throw new Unavailable("fora do ar (forçado pelo teste)");
        }
        return cents;
    }

    @Override
    public String carrier() {
        return "fake";
    }

    public int calls() {
        return calls;
    }
}
