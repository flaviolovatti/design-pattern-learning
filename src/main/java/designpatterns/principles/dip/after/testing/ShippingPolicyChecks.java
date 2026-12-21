package designpatterns.principles.dip.after.testing;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Check;
import designpatterns.principles.dip.Promise;
import designpatterns.principles.dip.ServerClock;
import designpatterns.principles.dip.after.domain.ShippingPolicy;

import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Os mesmos quatro testes, agora com o relógio e a transportadora nas mãos do teste. */
public final class ShippingPolicyChecks {

    private ShippingPolicyChecks() {
    }

    public static final String TODAY = "pago antes das 14 h sai hoje";
    public static final String FREE = "acima de R$ 299 tem frete grátis";
    public static final String QUOTED = "abaixo de R$ 299 cobra a cotação";
    public static final String FALLBACK = "transportadora fora do ar usa a tabela fixa";

    public record Result(List<Check> checks, int fakeCalls) { }

    public static Result run() {
        Clock at13 = ServerClock.at(LocalTime.of(13, 0));
        FakeQuotes fake = new FakeQuotes(2_500);
        List<Check> out = new ArrayList<>();
        Promise p1 = new ShippingPolicy(at13, fake).promise(Cart.SP_350);
        out.add(new Check(TODAY, p1.today(), p1.today() ? "sai hoje" : "sai amanhã"));
        Promise p2 = new ShippingPolicy(at13, fake).promise(Cart.SP_350);
        out.add(new Check(FREE, p2.freightCents() == 0, "frete " + designpatterns.common.Console.brl(p2.freightCents())));
        Promise p3 = new ShippingPolicy(at13, fake).promise(Cart.SP_120);
        out.add(new Check(QUOTED, p3.freightCents() == 2_500, p3.source()));
        FakeQuotes downFake = new FakeQuotes(2_500).down();
        Promise p4 = new ShippingPolicy(at13, downFake).promise(Cart.SP_120);
        out.add(new Check(FALLBACK, p4.source().equals("tabela fixa"), p4.source()));
        return new Result(out, fake.calls() + downFake.calls());
    }
}
