package designpatterns.architecture.aggregate;

import java.util.List;

/**
 * Os comandos que chegam ao pedido P-2001, vindos de lugares diferentes do sistema.
 * Os cenários 1, 2 e 4 rodam exatamente este roteiro, cada um com um modelo diferente.
 */
public sealed interface Step {

    String label();

    record Add(String who, String sku, int qty) implements Step {
        public String label() {
            return who + ": adicionar " + qty + "× " + Product.of(sku).name();
        }
    }

    record ApplyCoupon(String code) implements Step {
        public String label() {
            return "cliente: aplicar cupom " + code;
        }
    }

    record EditQuantity(String sku, int qty) implements Step {
        public String label() {
            return "tela de edição: " + Product.of(sku).name() + " para " + qty + " unidades";
        }
    }

    record OutOfStock(String sku) implements Step {
        public String label() {
            return "estoque: " + Product.of(sku).name() + " esgotado";
        }
    }

    record Pay() implements Step {
        public String label() {
            return "cliente: pagar";
        }
    }

    static List<Step> checkout() {
        return List.of(
                new Add("cliente", "FONE", 2),
                new Add("cliente", "CABO", 1),
                new ApplyCoupon("VALE50"),
                new EditQuantity("CABO", 9),
                new OutOfStock("CABO"),
                new Pay(),
                new Add("atendimento", "CAPA", 1));
    }
}
