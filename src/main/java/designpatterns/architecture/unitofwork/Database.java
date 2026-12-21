package designpatterns.architecture.unitofwork;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Um banco relacional de mentira, só o bastante para a demo: tabelas de linhas por id, transação
 * (begin/commit/rollback), uma chave estrangeira (order_items → orders), um log de cada comando
 * e um jeito de fazer as escritas numa tabela falharem, como um lock wait timeout.
 * Fora de transação, cada escrita vale na hora (autocommit).
 */
public final class Database {

    private Map<String, Map<String, Map<String, Object>>> tables = new LinkedHashMap<>();
    private Map<String, Map<String, Map<String, Object>>> saved;
    private final List<String> log = new ArrayList<>();
    private int writes;
    private String failTable;

    /** A partir de agora, toda escrita nesta tabela falha. */
    public void failOn(String table) {
        failTable = table;
    }

    public void begin() {
        if (saved != null) {
            throw new IllegalStateException("já existe uma transação aberta");
        }
        saved = copy(tables);
        log.add("BEGIN");
    }

    public void commit() {
        requireTx();
        saved = null;
        log.add("COMMIT");
    }

    public void rollback() {
        requireTx();
        tables = saved;
        saved = null;
        log.add("ROLLBACK");
    }

    public Optional<Map<String, Object>> find(String table, String id) {
        log.add("SELECT * FROM " + table + " WHERE id = '" + id + "'");
        Map<String, Object> row = rows(table).get(id);
        return row == null ? Optional.empty() : Optional.of(new LinkedHashMap<>(row));
    }

    public void insert(String table, String id, Map<String, Object> row) {
        write("INSERT INTO " + table + " ('" + id + "')", table);
        if (table.equals("order_items") && !rows("orders").containsKey(String.valueOf(row.get("order_id")))) {
            fail("FK violada: order_items.order_id = '" + row.get("order_id") + "' não existe em orders");
        }
        if (rows(table).containsKey(id)) {
            fail("chave duplicada: " + table + " '" + id + "'");
        }
        rows(table).put(id, new LinkedHashMap<>(row));
    }

    public void update(String table, String id, Map<String, Object> changes) {
        write("UPDATE " + table + " SET " + format(changes) + " WHERE id = '" + id + "'", table);
        Map<String, Object> row = rows(table).get(id);
        if (row == null) {
            fail(table + " '" + id + "' não existe");
        }
        row.putAll(changes);
    }

    public void delete(String table, String id) {
        write("DELETE FROM " + table + " WHERE id = '" + id + "'", table);
        rows(table).remove(id);
    }

    /** Leitura para a demo conferir o estado, sem passar pelo log. */
    public Optional<Map<String, Object>> peek(String table, String id) {
        return Optional.ofNullable(rows(table).get(id)).map(LinkedHashMap::new);
    }

    public int count(String table) {
        return rows(table).size();
    }

    public List<String> log() {
        return List.copyOf(log);
    }

    /** Quantas escritas (INSERT, UPDATE, DELETE) foram tentadas, com ou sem sucesso. */
    public int writes() {
        return writes;
    }

    public void resetStats() {
        log.clear();
        writes = 0;
    }

    private void write(String sql, String table) {
        log.add(sql);
        writes++;
        if (table.equals(failTable)) {
            fail("lock wait timeout exceeded em " + table);
        }
    }

    private void fail(String message) {
        log.add("  ✗ " + message);
        throw new DbException(message);
    }

    private void requireTx() {
        if (saved == null) {
            throw new IllegalStateException("nenhuma transação aberta");
        }
    }

    private Map<String, Map<String, Object>> rows(String table) {
        return tables.computeIfAbsent(table, t -> new LinkedHashMap<>());
    }

    private static String format(Map<String, Object> changes) {
        return changes.entrySet().stream()
                .map(e -> e.getKey() + " = " + (e.getValue() instanceof String s ? "'" + s + "'" : e.getValue()))
                .collect(Collectors.joining(", "));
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
