package designpatterns.api.retry.before;

import java.util.function.Supplier;

/** O retry ingênuo: repete na hora, o mesmo número de vezes para qualquer erro, sem pensar no servidor. */
public final class RetryImediato {

    private RetryImediato() {
    }

    // <region before>
    public static <T> T tentar(int maximo, Supplier<T> operacao) {
        RuntimeException ultimo = null;
        for (int i = 0; i < maximo; i++) {
            try {
                return operacao.get();
            } catch (RuntimeException e) {         // 400 e 503 são tratados do mesmo jeito
                ultimo = e;                         // e a próxima tentativa começa agora, sem espera
            }
        }
        throw ultimo;
    }
    // </region>
}
