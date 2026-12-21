package designpatterns.concurrency.immutability.before;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * O formatador de data guardado num campo estático "para não criar um por chamada".
 * SimpleDateFormat guarda um Calendar interno que muda a cada format/parse: duas threads
 * usando o mesmo objeto misturam as datas uma da outra, ou lançam exceção no parse.
 */
public final class SharedFormats {

    private SharedFormats() {
    }

    /** 💥 compartilhado entre todas as threads do checkout. */
    public static final SimpleDateFormat DELIVERY = new SimpleDateFormat("dd/MM/yyyy");

    public static String deliveryDate(Date d) {
        return DELIVERY.format(d);
    }
}
