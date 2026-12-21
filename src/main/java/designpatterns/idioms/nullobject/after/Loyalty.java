package designpatterns.idioms.nullobject.after;

/**
 * A fidelidade com duas ausências que antes eram o mesmo null:
 * {@link #NONE} (não participa: acumula zero, e isso é um comportamento legítimo) e
 * {@link #NOT_LOADED} (não foi carregada: usar é um erro, e o objeto falha alto).
 */
public interface Loyalty {

    long pointsFor(long totalCents);

    void credit(long points);

    long points();

    boolean member();

    /** Receita para o comprovante: "+N pontos" ou nada. */
    String receiptLine(long points);

    Loyalty NONE = new NoLoyalty();

    Loyalty NOT_LOADED = new NotLoaded();

    final class Account implements Loyalty {
        private long points;

        public Account(long points) {
            this.points = points;
        }

        @Override public long pointsFor(long totalCents) { return totalCents / 100; }
        @Override public void credit(long p) { points += p; }
        @Override public long points() { return points; }
        @Override public boolean member() { return true; }
        @Override public String receiptLine(long p) { return " · +" + p + " pontos"; }
    }

    /** O objeto nulo: não participa, então não ganha, não perde e não aparece. */
    final class NoLoyalty implements Loyalty {
        private NoLoyalty() {
        }

        @Override public long pointsFor(long totalCents) { return 0; }
        @Override public void credit(long p) { }
        @Override public long points() { return 0; }
        @Override public boolean member() { return false; }
        @Override public String receiptLine(long p) { return ""; }
    }

    /** Não é objeto nulo: é um marcador que denuncia o uso indevido do find "leve". */
    final class NotLoaded implements Loyalty {
        private NotLoaded() {
        }

        private static IllegalStateException fail() {
            return new IllegalStateException("fidelidade não carregada: use findCustomer, não findCustomerLight");
        }

        @Override public long pointsFor(long totalCents) { throw fail(); }
        @Override public void credit(long p) { throw fail(); }
        @Override public long points() { throw fail(); }
        @Override public boolean member() { throw fail(); }
        @Override public String receiptLine(long p) { throw fail(); }
    }
}
