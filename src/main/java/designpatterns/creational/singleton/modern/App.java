package designpatterns.creational.singleton.modern;

import java.util.concurrent.atomic.AtomicLong;

/**
 * MODERNO (2): "uma instância" como decisão de quem monta a aplicação, não da classe.
 *
 * <p>{@link IdGenerator} é uma classe comum, com construtor público. O {@code main} (a <em>composition root</em>)
 * cria uma e passa para quem precisa. Na produção há uma só; no teste, cada teste cria a sua.
 * É exatamente o que o escopo singleton do Spring faz: um bean por contêiner, não por JVM.
 */
public final class App {

    public static final class IdGenerator {
        private final AtomicLong next;
        public IdGenerator(long start) { this.next = new AtomicLong(start); }
        public long next() { return next.getAndIncrement(); }
    }

    /** A dependência aparece no construtor. Quem lê a classe sabe do que ela precisa. */
    public static final class OrderService {
        private final IdGenerator ids;
        public OrderService(IdGenerator ids) { this.ids = ids; }
        public String create() { return "PED-" + ids.next(); }
    }

    public static final class ReturnService {
        private final IdGenerator ids;
        public ReturnService(IdGenerator ids) { this.ids = ids; }
        public String create() { return "DEV-" + ids.next(); }
    }

    /** A composition root: o único lugar que decide quantas instâncias existem. */
    public record Wiring(OrderService orders, ReturnService returns) {
        public static Wiring production() {
            IdGenerator shared = new IdGenerator(1);        // uma para a aplicação inteira
            return new Wiring(new OrderService(shared), new ReturnService(shared));
        }
    }
}
