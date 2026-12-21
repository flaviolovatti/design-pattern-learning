package designpatterns.concurrency.immutability.after;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Um lock por depósito, e a regra que evita deadlock: travar sempre na mesma ordem (aqui,
 * alfabética), não na ordem "de onde sai, para onde vai". Duas transferências em sentidos
 * opostos travando na ordem de chegada esperam uma pela outra para sempre.
 */
public final class LockedWarehouses {

    private final Map<String, Integer> units = new HashMap<>();
    private final Map<String, ReentrantLock> locks = Map.of("SP", new ReentrantLock(), "RJ", new ReentrantLock());

    public LockedWarehouses(int sp, int rj) {
        units.put("SP", sp);
        units.put("RJ", rj);
    }

    /** A ordem global de travamento: qualquer par de depósitos, sempre do menor para o maior. */
    public static List<String> lockOrder(String a, String b) {
        return a.compareTo(b) < 0 ? List.of(a, b) : List.of(b, a);
    }

    public void transfer(String from, String to, int qty) {
        List<String> order = lockOrder(from, to);
        ReentrantLock first = locks.get(order.get(0));
        ReentrantLock second = locks.get(order.get(1));
        first.lock();
        try {
            second.lock();
            try {
                units.put(from, units.get(from) - qty);
                units.put(to, units.get(to) + qty);
            } finally {
                second.unlock();
            }
        } finally {
            first.unlock();
        }
    }

    public int units(String depot) {
        List<String> order = lockOrder("RJ", "SP");
        locks.get(order.get(0)).lock();
        locks.get(order.get(1)).lock();
        try {
            return units.get(depot);
        } finally {
            locks.get(order.get(1)).unlock();
            locks.get(order.get(0)).unlock();
        }
    }
}
