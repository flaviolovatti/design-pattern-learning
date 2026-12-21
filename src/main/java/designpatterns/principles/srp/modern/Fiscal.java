package designpatterns.principles.srp.modern;

import static designpatterns.common.Console.brl;

import designpatterns.principles.srp.modern.Orders.Line;
import designpatterns.principles.srp.modern.Orders.Order;

/**
 * O módulo do fiscal: funções puras sobre o record. A regra do imposto é um dado selado,
 * então o ticket FISCAL-482 vira trocar o valor da regra, sem editar a função.
 */
public final class Fiscal {

    private Fiscal() {
    }

    public sealed interface TaxRule {
        /** ICMS sobre o total já com o cupom, arredondado uma vez. */
        record OnChargedTotal(int ratePct) implements TaxRule { }

        /** FISCAL-482: sobre o preço cheio (cupom é desconto condicionado), arredondado por item. */
        record PerItemOnGross(int ratePct) implements TaxRule { }
    }

    public static final TaxRule CURRENT = new TaxRule.OnChargedTotal(18);
    public static final TaxRule FISCAL_482 = new TaxRule.PerItemOnGross(18);

    public static long base(Order o, TaxRule rule) {
        return switch (rule) {
            case TaxRule.OnChargedTotal r -> o.charged();
            case TaxRule.PerItemOnGross r -> o.lines().stream().mapToLong(Line::gross).sum();
        };
    }

    public static long tax(Order o, TaxRule rule) {
        return switch (rule) {
            case TaxRule.OnChargedTotal(int rate) -> (o.charged() * rate + 50) / 100;
            case TaxRule.PerItemOnGross(int rate) -> o.lines().stream().mapToLong(l -> (l.gross() * rate + 50) / 100).sum();
        };
    }

    public static String invoice(Order o, TaxRule rule) {
        return "NF " + o.id() + " · base " + brl(base(o, rule)) + " · ICMS " + brl(tax(o, rule));
    }
}
