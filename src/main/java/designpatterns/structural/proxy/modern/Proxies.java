package designpatterns.structural.proxy.modern;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;

/**
 * MODERNO: proxy dinâmico do JDK ({@link Proxy}). Uma classe de proxy é gerada em runtime para
 * <em>qualquer</em> interface; um único {@link InvocationHandler} intercepta todas as chamadas.
 * É assim que Spring AOP (com interfaces), Mockito, clientes Feign/Retrofit e JDBC pools funcionam.
 */
public final class Proxies {

    private Proxies() {
    }

    /** Cronometra todo método de qualquer interface. Uma implementação para todas as interfaces do sistema. */
    @SuppressWarnings("unchecked")
    public static <T> T timed(Class<T> type, T target, Consumer<String> log) {
        InvocationHandler h = (proxy, method, args) -> {
            long t = System.nanoTime();
            try {
                return method.invoke(target, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();                          // devolve a exceção original, não a embrulhada
            } finally {
                log.accept(type.getSimpleName() + "." + method.getName() + " " + (System.nanoTime() - t) / 1_000_000 + " ms");
            }
        };
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, h);
    }

    /** Audita só os métodos anotados com {@link Audited}, olhando a anotação na classe concreta. */
    @SuppressWarnings("unchecked")
    public static <T> T audited(Class<T> type, T target, Consumer<String> log) {
        InvocationHandler h = (proxy, method, args) -> {
            Method impl = target.getClass().getMethod(method.getName(), method.getParameterTypes());
            if (impl.isAnnotationPresent(Audited.class)) log.accept("[auditoria] " + method.getName() + (args == null ? "()" : java.util.Arrays.toString(args)));
            try {
                return method.invoke(target, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, h);
    }

    /** Um serviço comum, para mostrar a armadilha da autoinvocação. */
    public interface OrderService {
        void place(String orderId);
        void placeAll(java.util.List<String> orderIds);
    }

    public static final class OrderServiceImpl implements OrderService {
        @Audited
        @Override
        public void place(String orderId) {
            // grava o pedido
        }

        @Override
        public void placeAll(java.util.List<String> orderIds) {
            for (String id : orderIds) this.place(id);     // "this" é o objeto real, não o proxy
        }
    }
}
