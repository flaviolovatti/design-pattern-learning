package designpatterns.architecture.ports.before;

/** Configuração global, lida direto por quem precisa. Hoje: "pagafacil" ou "pixnow". */
public final class Config {

    private Config() {
    }

    public static String gateway = "pagafacil";
}
