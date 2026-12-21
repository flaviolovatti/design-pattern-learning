package designpatterns.architecture.unitofwork.after;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.Mailer;
import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.List;

/**
 * Fecha o pedido mudando objetos em memória e registrando-os numa UnitOfWork.
 * Nada vai ao banco até o commit, e o commit é tudo ou nada.
 */
public final class CheckoutService {

    private final Database db;
    private final Mailer mailer;

    public CheckoutService(Database db, Mailer mailer) {
        this.db = db;
        this.mailer = mailer;
    }

    /** Devolve quantas escritas o commit fez. */
    public int close(String customer, String orderId, List<Line> lines) {
        return plan(customer, orderId, lines, false).commit();
    }

    /** O mesmo fechamento, registrando os itens antes do pedido, como a importação do marketplace. */
    public int importItemsFirst(String customer, String orderId, List<Line> lines) {
        return plan(customer, orderId, lines, true).commit();
    }

    /** O erro comum: um efeito externo (e-mail) dentro da unidade, antes do commit. */
    public int closeAndNotify(String customer, String orderId, List<Line> lines) {
        UnitOfWork uow = plan(customer, orderId, lines, false);
        mailer.send(customer, "Pedido " + orderId + " confirmado");   // sai agora, e o ROLLBACK não o traz de volta
        return uow.commit();
    }

    private UnitOfWork plan(String customer, String orderId, List<Line> lines, boolean itemsFirst) {
        UnitOfWork uow = new UnitOfWork(db);
        Loader load = new Loader(db, uow);
        Order order = new Order(orderId, customer);
        if (!itemsFirst) {
            uow.registerNew(order);
        }
        for (Line line : lines) {
            uow.registerNew(order.add(line));
            uow.registerDirty(order);   // o total mudou; para um objeto novo, não custa nada
        }
        if (itemsFirst) {
            uow.registerNew(order);
        }
        for (Line line : lines) {
            load.stock(line.sku()).take(line.qty());   // carregado pela unidade: a mudança aparece no snapshot
        }
        order.close();
        load.loyalty(customer).credit((int) (order.totalCents() / 100));
        uow.registerRemoved(load.cart(customer));
        return uow;
    }
}
