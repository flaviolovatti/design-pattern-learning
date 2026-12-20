package designpatterns.architecture.specification.modern;

import designpatterns.architecture.specification.modern.Specs.DefectReported;
import designpatterns.architecture.specification.modern.Specs.Delivered;
import designpatterns.architecture.specification.modern.Specs.DeliveredDaysAgo;
import designpatterns.architecture.specification.modern.Specs.DeliveredWithin;
import designpatterns.architecture.specification.modern.Specs.Personalized;
import designpatterns.architecture.specification.modern.Specs.Spec;
import designpatterns.architecture.specification.modern.Specs.Vip;

/** A mesma política do after, como constantes: são dados imutáveis, sem relógio dentro. */
public final class ReturnRules {

    private ReturnRules() {
    }

    public static final Spec WITHDRAWAL = new Delivered()
            .and(new Personalized().not())
            .and(new DeliveredWithin(7).or(new Vip().and(new DeliveredWithin(30))))
            .named("arrependimento");

    public static final Spec WARRANTY = new Delivered()
            .and(new DefectReported())
            .and(new DeliveredWithin(90))
            .named("garantia");

    public static final Spec ELIGIBLE = WITHDRAWAL.or(WARRANTY);

    public static final Spec LAST_DAY_REMINDER = WITHDRAWAL.and(new DeliveredDaysAgo(6));
}
