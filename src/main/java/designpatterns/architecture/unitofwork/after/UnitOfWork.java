package designpatterns.architecture.unitofwork.after;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.DbException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A unidade de trabalho (Fowler, PoEAA): guarda o que foi criado, alterado e removido durante
 * uma operação de negócio, e escreve tudo de uma vez no commit, numa transação, em ordem de dependência.
 *
 * <ul>
 *   <li>registerNew / registerDirty / registerRemoved: o registro explícito, feito por quem muda o objeto;</li>
 *   <li>registerClean: o objeto carregado do banco, com um snapshot das colunas. No commit, o que mudou
 *       em relação ao snapshot vira UPDATE mesmo que ninguém tenha chamado registerDirty;</li>
 *   <li>cada objeto é escrito uma vez, não importa quantas vezes foi registrado.</li>
 * </ul>
 */
public final class UnitOfWork {

    /** Ordem das tabelas pelas chaves estrangeiras: o pai antes do filho nos INSERTs, o contrário nos DELETEs. */
    private static final List<String> TABLE_ORDER = List.of("orders", "order_items", "stock", "loyalty", "carts");

    private final Database db;
    private final Map<String, Entity> newObjects = new LinkedHashMap<>();
    private final Map<String, Entity> dirty = new LinkedHashMap<>();
    private final Map<String, Entity> removed = new LinkedHashMap<>();
    private final Map<String, Entity> clean = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> snapshots = new HashMap<>();
    private int dirtyCalls;

    public UnitOfWork(Database db) {
        this.db = db;
    }

    public void registerNew(Entity e) {
        String k = key(e);
        dirty.remove(k);
        newObjects.put(k, e);
    }

    public void registerDirty(Entity e) {
        dirtyCalls++;
        String k = key(e);
        if (newObjects.containsKey(k) || removed.containsKey(k)) {
            return;   // um objeto novo vai inteiro no INSERT; um removido não precisa de UPDATE
        }
        dirty.put(k, e);
    }

    public void registerRemoved(Entity e) {
        String k = key(e);
        if (newObjects.remove(k) != null) {
            return;   // criado e removido na mesma unidade: nada a escrever
        }
        dirty.remove(k);
        clean.remove(k);
        removed.put(k, e);
    }

    public void registerClean(Entity e) {
        String k = key(e);
        clean.put(k, e);
        snapshots.put(k, Map.copyOf(e.state()));
    }

    /** O mapa de identidade da unidade: o mesmo id devolve o mesmo objeto, em vez de uma segunda cópia. */
    public <T extends Entity> Optional<T> loaded(String table, String id, Class<T> type) {
        return Optional.ofNullable(clean.get(table + "/" + id)).map(type::cast);
    }

    public String summary() {
        long changedClean = clean.entrySet().stream().filter(en -> !en.getValue().state().equals(snapshots.get(en.getKey()))).count();
        return "novos " + newObjects.size() + " · registerDirty chamado " + dirtyCalls + "x, " + dirty.size() + " marcado(s)"
                + " · carregados " + clean.size() + ", com mudança desde o snapshot " + changedClean + " · removidos " + removed.size();
    }

    /** Uma transação, uma escrita por objeto, na ordem certa. Se uma escrita falha, ROLLBACK e nada fica no banco. */
    public int commit() {
        List<Entity> updates = new ArrayList<>(dirty.values());
        clean.forEach((k, e) -> {
            if (!dirty.containsKey(k) && !e.state().equals(snapshots.get(k))) {
                updates.add(e);
            }
        });
        int before = db.writes();
        db.begin();
        try {
            for (Entity e : sorted(newObjects.values(), false)) {
                db.insert(e.table(), e.id(), e.state());
            }
            for (Entity e : sorted(updates, false)) {
                Map<String, Object> changes = changedColumns(e);
                if (!changes.isEmpty()) {
                    db.update(e.table(), e.id(), changes);
                }
            }
            for (Entity e : sorted(removed.values(), true)) {
                db.delete(e.table(), e.id());
            }
            db.commit();
        } catch (DbException ex) {
            db.rollback();
            throw ex;
        } finally {
            newObjects.clear();
            dirty.clear();
            removed.clear();
            clean.clear();
            snapshots.clear();
        }
        return db.writes() - before;
    }

    private Map<String, Object> changedColumns(Entity e) {
        Map<String, Object> snapshot = snapshots.get(key(e));
        if (snapshot == null) {
            return e.state();
        }
        Map<String, Object> changed = new LinkedHashMap<>();
        e.state().forEach((col, v) -> {
            if (!v.equals(snapshot.get(col))) {
                changed.put(col, v);
            }
        });
        return changed;
    }

    private static List<Entity> sorted(Collection<Entity> entities, boolean reverse) {
        Comparator<Entity> byTable = Comparator.comparingInt(e -> TABLE_ORDER.indexOf(e.table()));
        return entities.stream().sorted(reverse ? byTable.reversed() : byTable).toList();
    }

    private static String key(Entity e) {
        return e.table() + "/" + e.id();
    }
}
