package designpatterns.creational.singleton.before;

/**
 * ANTES (2): o problema que não é de threads. Um singleton é estado global com outro nome.
 * {@link OrderService} usa o gerador escondido dentro do método: não aparece na assinatura,
 * não dá para trocar no teste, e um teste deixa o contador sujo para o próximo.
 */
public final class IdGenerator {

    private static final IdGenerator INSTANCE = new IdGenerator();
    private long next = 1;

    private IdGenerator() {
    }

    public static IdGenerator getInstance() {
        return INSTANCE;
    }

    public synchronized long next() {
        return next++;
    }

    public static final class OrderService {
        public String create() {
            return "PED-" + IdGenerator.getInstance().next();   // dependência escondida
        }
    }
}
