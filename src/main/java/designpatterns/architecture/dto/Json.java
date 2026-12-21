package designpatterns.architecture.dto;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Um serializador JSON mínimo por reflexão, só o bastante para a demo ser honesta: percorre todos os campos
 * de qualquer objeto (como o Jackson percorre getters), abre os Lazy (disparando a consulta) e segue referências.
 * Num ciclo, ele desce até a profundidade 64 e para com um "StackOverflowError simulado".
 * Também faz o caminho inverso: copia um corpo de requisição (já parseado em Map) para um objeto ou um record.
 */
public final class Json {

    public static final int MAX_DEPTH = 64;

    private final Set<String> ignored;

    private Json(Set<String> ignored) {
        this.ignored = ignored;
    }

    public static Json writer() {
        return new Json(Set.of());
    }

    /** O remendo do @JsonIgnore: pula um campo de um tipo. */
    public Json ignoring(Class<?> type, String field) {
        Set<String> s = new HashSet<>(ignored);
        s.add(type.getSimpleName() + "." + field);
        return new Json(Set.copyOf(s));
    }

    public static String write(Object o) {
        return writer().toJson(o);
    }

    public String toJson(Object o) {
        return stringify(tree(o));
    }

    /** Converte para Map / List / String / Number / Boolean / null, na ordem de declaração dos campos. */
    public Object tree(Object o) {
        return tree(o, 0, new ArrayList<>());
    }

    private Object tree(Object o, int depth, List<String> path) {
        if (depth > MAX_DEPTH) {
            throw new CycleException(path);
        }
        if (o == null || o instanceof String || o instanceof Number || o instanceof Boolean) {
            return o;
        }
        if (o instanceof Enum<?> e) {
            return e.name();
        }
        if (o instanceof Lazy<?> lazy) {
            return tree(lazy.get(), depth, path);
        }
        if (o instanceof Collection<?> c) {
            List<Object> out = new ArrayList<>();
            for (Object x : c) {
                out.add(tree(x, depth + 1, path));
            }
            return out;
        }
        if (o instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, v) -> out.put(String.valueOf(k), tree(v, depth + 1, path)));
            return out;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        String type = o.getClass().getSimpleName();
        if (o instanceof Record r) {
            for (RecordComponent rc : r.getClass().getRecordComponents()) {
                out.put(rc.getName(), field(type, rc.getName(), invoke(rc, r), depth, path));
            }
            return out;
        }
        for (Field f : o.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || Modifier.isTransient(f.getModifiers()) || f.isSynthetic()) {
                continue;
            }
            if (ignored.contains(type + "." + f.getName())) {
                continue;
            }
            f.setAccessible(true);
            try {
                out.put(f.getName(), field(type, f.getName(), f.get(o), depth, path));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return out;
    }

    private Object field(String type, String name, Object value, int depth, List<String> path) {
        path.add(type + "." + name);
        Object t = tree(value, depth + 1, path);
        path.remove(path.size() - 1);
        return t;
    }

    private static Object invoke(RecordComponent rc, Record r) {
        try {
            return rc.getAccessor().invoke(r);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }

    /** JSON compacto, sem espaços, como sai na rede. */
    public static String stringify(Object t) {
        StringBuilder sb = new StringBuilder();
        append(sb, t);
        return sb.toString();
    }

    private static void append(StringBuilder sb, Object t) {
        if (t == null) {
            sb.append("null");
        } else if (t instanceof String s) {
            sb.append('"');
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    default -> {
                        if (c < 0x20) {
                            sb.append(String.format("\\u%04x", (int) c));
                        } else {
                            sb.append(c);
                        }
                    }
                }
            }
            sb.append('"');
        } else if (t instanceof Map<?, ?> m) {
            sb.append('{');
            boolean first = true;
            for (var e : m.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                append(sb, String.valueOf(e.getKey()));
                sb.append(':');
                append(sb, e.getValue());
            }
            sb.append('}');
        } else if (t instanceof List<?> l) {
            sb.append('[');
            for (int i = 0; i < l.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                append(sb, l.get(i));
            }
            sb.append(']');
        } else {
            sb.append(t);
        }
    }

    /** Tamanho em bytes do JSON, em UTF-8. */
    public static int bytes(String json) {
        return json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    }

    /** O lado do app: lê o texto que chegou pela rede de volta para Map / List / String / Long / Boolean / null. */
    public static Object parse(String json) {
        int[] at = {0};
        Object v = value(json, at);
        return v;
    }

    private static Object value(String s, int[] at) {
        char c = s.charAt(at[0]);
        switch (c) {
            case '{' -> {
                Map<String, Object> m = new LinkedHashMap<>();
                at[0]++;
                if (s.charAt(at[0]) == '}') {
                    at[0]++;
                    return m;
                }
                while (true) {
                    String k = (String) value(s, at);
                    at[0]++; // ':'
                    m.put(k, value(s, at));
                    if (s.charAt(at[0]++) == '}') {
                        return m;
                    }
                }
            }
            case '[' -> {
                List<Object> l = new ArrayList<>();
                at[0]++;
                if (s.charAt(at[0]) == ']') {
                    at[0]++;
                    return l;
                }
                while (true) {
                    l.add(value(s, at));
                    if (s.charAt(at[0]++) == ']') {
                        return l;
                    }
                }
            }
            case '"' -> {
                StringBuilder sb = new StringBuilder();
                at[0]++;
                while (s.charAt(at[0]) != '"') {
                    char x = s.charAt(at[0]++);
                    if (x == '\\') {
                        char e = s.charAt(at[0]++);
                        if (e == 'u') {
                            sb.append((char) Integer.parseInt(s.substring(at[0], at[0] + 4), 16));
                            at[0] += 4;
                        } else {
                            sb.append(e);
                        }
                    } else {
                        sb.append(x);
                    }
                }
                at[0]++;
                return sb.toString();
            }
            default -> {
                int start = at[0];
                while (at[0] < s.length() && ",]}".indexOf(s.charAt(at[0])) < 0) {
                    at[0]++;
                }
                String w = s.substring(start, at[0]);
                return switch (w) {
                    case "null" -> null;
                    case "true" -> Boolean.TRUE;
                    case "false" -> Boolean.FALSE;
                    default -> Long.parseLong(w);
                };
            }
        }
    }

    // ---------- entrada ----------

    /**
     * Copia cada chave do corpo para o campo de mesmo nome do alvo, como um binder de framework.
     * Com failOnUnknown = false, chave sem campo é ignorada; com true, a requisição é recusada.
     */
    public static <T> T bind(Map<String, Object> body, T target, boolean failOnUnknown) {
        for (var e : body.entrySet()) {
            Field f = findField(target.getClass(), e.getKey());
            if (f == null) {
                if (failOnUnknown) {
                    throw new UnknownFieldException(e.getKey());
                }
                continue;
            }
            f.setAccessible(true);
            try {
                f.set(target, convert(e.getValue(), f.getType()));
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException(ex);
            }
        }
        return target;
    }

    /** Monta um record pelo construtor canônico; chave que não é componente recusa a requisição. */
    public static <R extends Record> R read(Map<String, Object> body, Class<R> type) {
        RecordComponent[] rcs = type.getRecordComponents();
        Set<String> names = new HashSet<>();
        for (RecordComponent rc : rcs) {
            names.add(rc.getName());
        }
        for (String k : body.keySet()) {
            if (!names.contains(k)) {
                throw new UnknownFieldException(k);
            }
        }
        Object[] args = new Object[rcs.length];
        Class<?>[] types = new Class<?>[rcs.length];
        for (int i = 0; i < rcs.length; i++) {
            types[i] = rcs[i].getType();
            args[i] = convert(body.get(rcs[i].getName()), types[i]);
        }
        try {
            return type.getDeclaredConstructor(types).newInstance(args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field findField(Class<?> c, String name) {
        for (Field f : c.getDeclaredFields()) {
            if (f.getName().equals(name) && !Modifier.isStatic(f.getModifiers())) {
                return f;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Object v, Class<?> type) {
        if (v == null) {
            return type == long.class ? 0L : type == int.class ? 0 : null;
        }
        if ((type == long.class || type == Long.class) && v instanceof Number n) {
            return n.longValue();
        }
        if ((type == int.class || type == Integer.class) && v instanceof Number n) {
            return n.intValue();
        }
        if (type.isEnum() && v instanceof String s) {
            return Enum.valueOf((Class) type, s);
        }
        return v;
    }

    /** O estouro de pilha de um ciclo, simulado na profundidade 64 para a demo não cair de verdade. */
    public static final class CycleException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public CycleException(List<String> path) {
            super("StackOverflowError (simulado na profundidade " + MAX_DEPTH + "): "
                    + String.join(" → ", path.subList(0, Math.min(4, path.size()))) + " → …");
        }
    }

    /** O 400 de um campo que a API não aceita. */
    public static final class UnknownFieldException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UnknownFieldException(String field) {
            super("campo não aceito: " + field);
        }
    }
}
