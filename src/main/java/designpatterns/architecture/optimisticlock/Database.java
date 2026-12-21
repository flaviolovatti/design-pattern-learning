package designpatterns.architecture.optimisticlock;

import designpatterns.common.Console;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O banco do back-office de catálogo, de mentira. Cada método é um comando SQL atômico, e cada um fica
 * registrado no log para a demo mostrar o que de fato chegou ao banco. Não há transação aberta entre um
 * request e outro: a "tela de edição" é uma transação de negócio que dura minutos, e o banco não sabe dela.
 *
 * <p>{@link #beforeNextWrite(Runnable)} injeta outra escrita logo antes do próximo comando de escrita,
 * para reproduzir de forma determinística uma corrida entre dois requests.
 */
public final class Database {

    /** Um lock de edição gravado no banco (Pessimistic Offline Lock): quem tem, até quando. */
    public record Lock(String sku, String owner, int expiresAt) { }

    private final Map<String, Row> products = new LinkedHashMap<>();
    private final Map<String, Lock> locks = new HashMap<>();
    private final List<String> log = new ArrayList<>();
    private Runnable beforeNextWrite;

    public void seed(Row row) {
        products.put(row.sku(), row);
    }

    public Row select(String sku) {
        Row r = products.get(sku);
        log.add("SELECT * FROM product WHERE sku = '" + sku + "'  → v" + r.version());
        return r;
    }

    /** Lê sem registrar no log: é o "olhar a tabela" da demo, não um comando da aplicação. */
    public Row peek(String sku) {
        return products.get(sku);
    }

    /**
     * UPDATE sem a versão no WHERE: grava o objeto inteiro por cima do que estiver lá.
     * A versão é incrementada, mas ninguém confere.
     */
    public int updateBlind(Row r) {
        runInterleaved();
        Row current = products.get(r.sku());
        products.put(r.sku(), r.withVersion(current.version() + 1));
        log.add("UPDATE product SET " + set(r) + ", version = version + 1 WHERE sku = '" + r.sku() + "'  → 1 linha");
        return 1;
    }

    /**
     * Compare-and-set em um comando só: o banco confere a versão e grava na mesma instrução,
     * então nada passa entre a conferência e a escrita.
     */
    public int updateIfVersion(Row r, long expected) {
        runInterleaved();
        Row current = products.get(r.sku());
        int n = current.version() == expected ? 1 : 0;
        if (n == 1) {
            products.put(r.sku(), r.withVersion(expected + 1));
        }
        log.add("UPDATE product SET " + set(r) + ", version = " + (expected + 1)
                + " WHERE sku = '" + r.sku() + "' AND version = " + expected + "  → " + n + (n == 1 ? " linha" : " linhas"));
        return n;
    }

    /** Grava o lock se não houver um válido de outra pessoa. Devolve o lock de quem segura o registro. */
    public Lock tryLock(String sku, String owner, int now, int ttlMinutes) {
        runInterleaved();
        Lock held = locks.get(sku);
        if (held == null || held.expiresAt() <= now || held.owner().equals(owner)) {
            Lock mine = new Lock(sku, owner, now + ttlMinutes);
            locks.put(sku, mine);
            log.add("INSERT INTO edit_lock (sku, owner, expires_at) VALUES ('" + sku + "', '" + owner + "', '"
                    + Clock.hhmm(mine.expiresAt()) + "')" + (held != null && !held.owner().equals(owner) ? "  (o de " + held.owner() + " tinha expirado)" : ""));
            return mine;
        }
        log.add("INSERT INTO edit_lock ...  → recusado: " + held.owner() + " segura até " + Clock.hhmm(held.expiresAt()));
        return held;
    }

    public Optional<Lock> lockOf(String sku) {
        return Optional.ofNullable(locks.get(sku));
    }

    public void unlock(String sku, String owner) {
        Lock held = locks.get(sku);
        if (held != null && held.owner().equals(owner)) {
            locks.remove(sku);
            log.add("DELETE FROM edit_lock WHERE sku = '" + sku + "' AND owner = '" + owner + "'");
        }
    }

    /** Na próxima escrita, roda esta outra escrita antes (uma vez só). */
    public void beforeNextWrite(Runnable other) {
        beforeNextWrite = other;
    }

    private void runInterleaved() {
        Runnable r = beforeNextWrite;
        beforeNextWrite = null;
        if (r != null) {
            r.run();
        }
    }

    /** Devolve os comandos desde a última chamada e limpa o log. */
    public List<String> drainLog() {
        List<String> out = List.copyOf(log);
        log.clear();
        return out;
    }

    private static String set(Row r) {
        return "price = " + r.priceCents() + ", description = '" + abbreviate(r.description()) + "', stock = " + r.stock();
    }

    private static String abbreviate(String s) {
        return s.length() <= 40 ? s : s.substring(0, 39) + "…";
    }

    /** Uma linha resumida da linha do produto, para a demo. */
    public static String show(Row r) {
        return "v" + r.version() + " · " + Console.brl(r.priceCents()) + " · \"" + r.description() + "\" · estoque " + r.stock();
    }
}
