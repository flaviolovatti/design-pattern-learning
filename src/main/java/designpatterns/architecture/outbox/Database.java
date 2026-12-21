package designpatterns.architecture.outbox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * O banco do serviço de pedidos, de mentira: tabelas de linhas por id, transação (begin/commit/rollback)
 * e um jeito de fazer os INSERTs de uma tabela falharem para certos ids. Fora de transação, cada escrita
 * vale na hora. Se o processo cai com a transação aberta, o banco desfaz tudo ({@link #connectionLost()}).
 */
public final class Database {

    private Map<String, Map<String, Map<String, Object>>> tables = new LinkedHashMap<>();
    private Map<String, Map<String, Map<String, Object>>> saved;
    private String failTable;
    private Predicate<String> failIds = id -> false;
    private long sequence;

    /** A partir de agora, os INSERTs nesta tabela falham para os ids que passam no filtro. */
    public void failInsertsWhen(String table, Predicate<String> ids) {
        failTable = table;
        failIds = ids;
    }

    public void begin() {
        if (saved != null) {
            throw new IllegalStateException("já existe uma transação aberta");
        }
        saved = copy(tables);
    }

    public void commit() {
        requireTx();
        saved = null;
    }

    public void rollback() {
        requireTx();
        tables = saved;
        saved = null;
    }

    /** A conexão caiu com a transação aberta: o banco faz o rollback sozinho. */
    public void connectionLost() {
        if (saved != null) {
            rollback();
        }
    }

    /** Uma sequência, como a de um banco: não volta no rollback, então pode ter buracos. */
    public long nextSequence() {
        return ++sequence;
    }

    public void insert(String table, String id, Map<String, Object> row) {
        if (table.equals(failTable) && failIds.test(id)) {
            throw new DbException("INSERT INTO " + table + " ('" + id + "') violou uma constraint");
        }
        if (rows(table).containsKey(id)) {
            throw new DbException("chave duplicada: " + table + " '" + id + "'");
        }
        rows(table).put(id, new LinkedHashMap<>(row));
    }

    public void update(String table, String id, Map<String, Object> changes) {
        Map<String, Object> row = rows(table).get(id);
        if (row == null) {
            throw new DbException(table + " '" + id + "' não existe");
        }
        row.putAll(changes);
    }

    public Optional<Map<String, Object>> find(String table, String id) {
        return Optional.ofNullable(rows(table).get(id)).map(LinkedHashMap::new);
    }

    /** SELECT * FROM table WHERE filtro ORDER BY ordem. */
    public List<Map<String, Object>> select(String table, Predicate<Map<String, Object>> filter, Comparator<Map<String, Object>> order) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows(table).values()) {
            if (filter.test(row)) {
                out.add(new LinkedHashMap<>(row));
            }
        }
        out.sort(order);
        return out;
    }

    public int count(String table) {
        return rows(table).size();
    }

    private void requireTx() {
        if (saved == null) {
            throw new IllegalStateException("nenhuma transação aberta");
        }
    }

    private Map<String, Map<String, Object>> rows(String table) {
        return tables.computeIfAbsent(table, t -> new LinkedHashMap<>());
    }

    private static Map<String, Map<String, Map<String, Object>>> copy(Map<String, Map<String, Map<String, Object>>> src) {
        Map<String, Map<String, Map<String, Object>>> out = new LinkedHashMap<>();
        src.forEach((table, rows) -> {
            Map<String, Map<String, Object>> copyRows = new LinkedHashMap<>();
            rows.forEach((id, row) -> copyRows.put(id, new LinkedHashMap<>(row)));
            out.put(table, copyRows);
        });
        return out;
    }
}
