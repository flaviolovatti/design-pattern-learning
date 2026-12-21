package designpatterns.concurrency.immutability.before;

import java.util.HashMap;
import java.util.Map;

/** Dois depósitos e uma transferência sem trava: tirar de um e pôr no outro são quatro passos soltos. */
public final class UnsafeWarehouses {

    private final Map<String, Integer> units = new HashMap<>();

    public UnsafeWarehouses(int sp, int rj) {
        units.put("SP", sp);
        units.put("RJ", rj);
    }

    public int read(String depot) {
        return units.get(depot);
    }

    public void write(String depot, int value) {
        units.put(depot, value);
    }

    public void transfer(String from, String to, int qty) {
        write(from, read(from) - qty);
        write(to, read(to) + qty);
    }

    public int total() {
        return read("SP") + read("RJ");
    }
}
