package designpatterns.architecture.identitymap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Um banco relacional de mentira, só o bastante para a demo: tabelas de linhas (coluna → valor),
 * cópia na leitura e na escrita (como um banco de verdade) e um log com cada ida ao banco.
 */
public final class Database {

    private final Map<String, List<Map<String, Object>>> tables = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();

    public List<Map<String, Object>> select(String table, String where, Predicate<Map<String, Object>> filter) {
        log.add("SELECT * FROM " + table + " WHERE " + where);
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

    /** Devolve quantas linhas mudaram, como um UPDATE de verdade. */
    public int update(String table, String where, Predicate<Map<String, Object>> filter, Map<String, Object> changes) {
        StringBuilder set = new StringBuilder();
        changes.forEach((k, v) -> set.append(set.isEmpty() ? "" : ", ").append(k).append(" = ")
                .append(v instanceof String ? "'" + v + "'" : v));
        log.add("UPDATE " + table + " SET " + set + " WHERE " + where);
        int n = 0;
        for (Map<String, Object> row : rows(table)) {
            if (filter.test(row)) {
                row.putAll(changes);
                n++;
            }
        }
        return n;
    }

    private List<Map<String, Object>> rows(String table) {
        return tables.computeIfAbsent(table, t -> new ArrayList<>());
    }

    /** Quantos SELECT foram feitos numa tabela desde o último resetStats(). */
    public int selectsOn(String table) {
        return (int) log.stream().filter(l -> l.startsWith("SELECT * FROM " + table + " ")).count();
    }

    public int updatesOn(String table) {
        return (int) log.stream().filter(l -> l.startsWith("UPDATE " + table + " ")).count();
    }

    public List<String> log() {
        return List.copyOf(log);
    }

    public void resetStats() {
        log.clear();
    }
}
