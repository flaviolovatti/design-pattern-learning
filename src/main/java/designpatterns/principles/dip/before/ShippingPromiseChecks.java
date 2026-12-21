package designpatterns.principles.dip.before;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Check;
import designpatterns.principles.dip.Promise;

import java.util.ArrayList;
import java.util.List;

/**
 * Os testes da regra, do jeito que dá para escrever: sem controlar o relógio nem a transportadora.
 * Cada um chama a regra e torce.
 */
public final class ShippingPromiseChecks {

    private ShippingPromiseChecks() {
    }

    public static final String TODAY = "pago antes das 14 h sai hoje";
    public static final String FREE = "acima de R$ 299 tem frete grátis";
    public static final String QUOTED = "abaixo de R$ 299 cobra a cotação";
    public static final String FALLBACK = "transportadora fora do ar usa a tabela fixa";

    public static List<Check> run() {
        ShippingPromise rule = new ShippingPromise();
        List<Check> out = new ArrayList<>();
        Promise p1 = rule.promise(Cart.SP_350);   // não há como dizer "pago às 13 h": vale a hora da máquina
        out.add(new Check(TODAY, p1.today(), p1.today() ? "sai hoje" : "sai amanhã"));
        Promise p2 = rule.promise(Cart.SP_350);
        out.add(new Check(FREE, p2.freightCents() == 0, "frete " + designpatterns.common.Console.brl(p2.freightCents())));
        Promise p3 = rule.promise(Cart.SP_120);   // o teste precisa saber a tabela dos Correios
        out.add(new Check(QUOTED, p3.source().equals("Correios") && p3.freightCents() == 3_330, p3.source()));
        Promise p4 = rule.promise(Cart.SP_120);   // não há como derrubar os Correios daqui
        out.add(new Check(FALLBACK, p4.source().equals("tabela fixa"), p4.source()));
        return out;
    }
}
