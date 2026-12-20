package designpatterns.behavioral.visitor.after;

import designpatterns.behavioral.visitor.after.Items.Digital;
import designpatterns.behavioral.visitor.after.Items.GiftCard;
import designpatterns.behavioral.visitor.after.Items.Physical;
import designpatterns.behavioral.visitor.after.Items.Service;
import designpatterns.behavioral.visitor.after.Items.Subscription;

/**
 * Uma operação sobre todos os tipos de item. Um método por tipo, sem default:
 * um tipo novo é um método novo aqui, e cada visitante deixa de compilar até tratá-lo.
 */
public interface ItemVisitor<R> {

    R visitPhysical(Physical item);

    R visitDigital(Digital item);

    R visitService(Service item);

    R visitGiftCard(GiftCard item);

    R visitSubscription(Subscription item);
}
