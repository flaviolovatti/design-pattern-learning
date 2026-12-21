package designpatterns.principles.dip;

import java.time.LocalTime;

/** Configuração global, lida direto por quem quiser. Os valores de negócio também moram aqui no "antes". */
public final class Config {

    private Config() {
    }

    public static final LocalTime CUTOFF = LocalTime.of(14, 0);
    /** Subiu de R$ 199 para R$ 299 no mês passado. */
    public static final long FREE_SHIPPING_CENTS = 29_900;
    public static final long FIXED_TABLE_CENTS = 3_490;
    public static final String CORREIOS_URL = "https://api.correios.example/preco";
    public static final String CORREIOS_TOKEN = "tok-prod-7f3a";
    public static final String JADLOG_KEY = "jad-prod-91c2";
    public static final String CARRIER = "correios";
}
