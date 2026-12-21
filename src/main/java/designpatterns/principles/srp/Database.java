package designpatterns.principles.srp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Um banco de mentira: guarda linhas por tabela e conta as escritas. */
public final class Database {

    private final Map<String, List<Map<String, Object>>> tables = new LinkedHashMap<>();
    private int writes;

    public void insert(String table, Map<String, Object> row) {
        tables.computeIfAbsent(table, t -> new ArrayList<>()).add(new LinkedHashMap<>(row));
        writes++;
    }

    public List<Map<String, Object>> rows(String table) {
        return List.copyOf(tables.getOrDefault(table, List.of()));
    }

    public int writes() {
        return writes;
    }
}
