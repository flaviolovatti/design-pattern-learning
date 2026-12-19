package designpatterns.creational.singleton.before;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * ANTES: o singleton "de livro" escrito sem pensar em threads.
 *
 * <p>Duas threads chegam juntas, as duas veem {@code instance == null}, as duas constroem.
 * Cada uma lê o arquivo de configuração, abre o seu pool de conexões, e o "único" objeto
 * existe em várias cópias. Sem {@code volatile}, uma thread pode ainda ver o objeto pela metade.
 */
public final class AppConfig {

    public static final AtomicInteger constructed = new AtomicInteger();
    private static AppConfig instance;

    private AppConfig() {
        constructed.incrementAndGet();
        try {
            Thread.sleep(20);    // ler arquivo, validar, abrir pool...
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    /** Só para a demo poder repetir o experimento. */
    public static void resetForDemo() {
        instance = null;
        constructed.set(0);
    }
}
