package designpatterns.idioms.valueobject.after;

/**
 * Depois: o CEP como objeto de valor. Normaliza na entrada (tira espaço e hífen), recusa o que
 * não tem 8 dígitos e compara pelos dígitos: as três formas do mesmo CEP são o mesmo objeto de valor.
 */
public final class Cep {

    private final String digits;

    private Cep(String digits) {
        this.digits = digits;
    }

    /** Aceita "01310100", "01310-100" e " 01310-100 "; recusa hífen fora do lugar, letras e tamanho errado. */
    public static Cep parse(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("CEP vazio");
        }
        String s = raw.strip();
        if (!s.matches("\\d{5}-?\\d{3}")) {
            throw new IllegalArgumentException("CEP inválido: \"" + raw + "\"");
        }
        return new Cep(s.replace("-", ""));
    }

    public String digits() {
        return digits;
    }

    /** O primeiro dígito: a região postal. */
    public int region() {
        return digits.charAt(0) - '0';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Cep)) {
            return false;
        }
        return digits.equals(((Cep) o).digits);
    }

    @Override
    public int hashCode() {
        return digits.hashCode();
    }

    @Override
    public String toString() {
        return digits.substring(0, 5) + "-" + digits.substring(5);
    }
}
