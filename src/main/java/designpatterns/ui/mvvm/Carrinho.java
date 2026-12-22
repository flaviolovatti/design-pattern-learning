package designpatterns.ui.mvvm;

import java.util.Optional;

/** O modelo de domínio: sabe calcular, não sabe nada sobre telas. */
public record Carrinho(int quantidade, long precoUnitario, String cupom) {

    public Carrinho {
        if (quantidade < 1) throw new IllegalArgumentException("quantidade >= 1");
    }

    public long subtotal() {
        return quantidade * precoUnitario;
    }

    public Optional<Long> desconto() {
        return switch (cupom) {
            case "" -> Optional.of(0L);
            case "BEMVINDO" -> Optional.of(subtotal() / 10);
            case "FRETE5" -> Optional.of(500L);
            default -> Optional.empty();           // cupom inválido
        };
    }

    public long total() {
        return subtotal() - desconto().orElse(0L);
    }
}
