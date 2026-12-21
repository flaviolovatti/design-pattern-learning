package designpatterns.principles.srp.modern;

import static designpatterns.common.Console.brl;

import designpatterns.principles.srp.modern.Marketing.Email;
import designpatterns.principles.srp.modern.Orders.Order;

/**
 * O exagero: o mesmo e-mail do marketing quebrado em uma classe por método, em nome do SRP.
 * Todas respondem ao mesmo ator e mudam juntas, então separar só espalha uma mudança por vários arquivos.
 */
public final class Overkill {

    private Overkill() {
    }

    public static final class PaidCalculator { public long paid(Order o) { return o.charged(); } }

    public static final class SavingsCalculator { public long savings(Order o) { return o.coupon(); } }

    public static final class MoneyFormatter { public String format(long cents) { return brl(cents); } }

    public static final class SubjectBuilder { public String subject(Order o) { return "Seu pedido " + o.id(); } }

    public static final class PaidSentenceBuilder {
        private final MoneyFormatter money = new MoneyFormatter();
        public String sentence(long paid) { return "Você pagou " + money.format(paid); }
    }

    public static final class SavingsSentenceBuilder {
        private final MoneyFormatter money = new MoneyFormatter();
        public String sentence(long savings) { return " e economizou " + money.format(savings) + " com o cupom."; }
    }

    public static final class BodyAssembler {
        public String body(String paidSentence, String savingsSentence) { return paidSentence + savingsSentence; }
    }

    public static final class RecipientResolver { public String to(Order o) { return o.email(); } }

    /** A "fábrica" que liga as oito peças acima. */
    public static final class EmailFactory {
        private final PaidCalculator paid = new PaidCalculator();
        private final SavingsCalculator savings = new SavingsCalculator();
        private final SubjectBuilder subject = new SubjectBuilder();
        private final PaidSentenceBuilder paidSentence = new PaidSentenceBuilder();
        private final SavingsSentenceBuilder savingsSentence = new SavingsSentenceBuilder();
        private final BodyAssembler body = new BodyAssembler();
        private final RecipientResolver to = new RecipientResolver();

        public Email email(Order o) {
            return new Email(to.to(o), subject.subject(o),
                    body.body(paidSentence.sentence(paid.paid(o)), savingsSentence.sentence(savings.savings(o))));
        }
    }
}
