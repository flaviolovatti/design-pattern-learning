package designpatterns.architecture.datamapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Um banco relacional de mentira, só o bastante para a demo: tabelas de linhas (coluna → valor),
 * cópia na leitura e na escrita (como um banco de verdade), migração de esquema e um log com cada ida ao banco.
 */
public final class Database {

    private final Map<String, List<Map<String, Object>>> tables = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();

    public List<Map<String, Object>> select(String table, String where, Predicate<Map<String, Object>> filter) {
        log.add("SELECT * FROM " + table + (where.isEmpty() ? "" : " WHERE " + where));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows(table)) {
            if (filter.test(row)) {
                out.add(new LinkedHashMap<>(row));
            }
        }
        return out;
    }

    public void insert(String table, Map<String, Object> row) {
        log.add("INSERT INTO " + table + " " + row.keySet());
        rows(table).add(new LinkedHashMap<>(row));
    }

    /** Devolve quantas linhas mudaram, como um UPDATE de verdade. Coluna desconhecida é criada (o banco de mentira é tolerante). */
    public int update(String table, String where, Predicate<Map<String, Object>> filter, Map<String, Object> changes) {
        log.add("UPDATE " + table + " SET " + changes + " WHERE " + where);
        int n = 0;
        for (Map<String, Object> row : rows(table)) {
            if (filter.test(row)) {
                row.putAll(changes);
                n++;
            }
        }
        return n;
    }

    /** Migração de esquema: aplica a transformação a todas as linhas da tabela. */
    public void alter(String table, String ddl, Consumer<Map<String, Object>> perRow) {
        log.add("ALTER TABLE " + table + " " + ddl);
        rows(table).forEach(perRow);
    }

    /** As colunas da primeira linha, para mostrar o esquema atual. */
    public List<String> columns(String table) {
        return rows(table).isEmpty() ? List.of() : List.copyOf(rows(table).get(0).keySet());
    }

    private List<Map<String, Object>> rows(String table) {
        return tables.computeIfAbsent(table, t -> new ArrayList<>());
    }

    public int queries() {
        return log.size();
    }

    public List<String> log() {
        return List.copyOf(log);
    }

    public void resetStats() {
        log.clear();
    }
}
