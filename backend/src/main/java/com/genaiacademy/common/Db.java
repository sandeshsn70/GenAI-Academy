package com.genaiacademy.common;

import java.util.*;

/** Small helpers for JdbcClient result maps, so the API stays camelCase. */
public final class Db {
    private Db() {}

    public static Map<String, Object> camel(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((key, value) -> {
            StringBuilder name = new StringBuilder();
            boolean upper = false;
            for (char c : key.toCharArray()) {
                if (c == '_') upper = true;
                else { name.append(upper ? Character.toUpperCase(c) : c); upper = false; }
            }
            out.put(name.toString(), value);
        });
        return out;
    }

    public static List<Map<String, Object>> camel(List<Map<String, Object>> rows) {
        return rows.stream().map(Db::camel).toList();
    }

    public static Map<String, Object> first(List<Map<String, Object>> rows, String what) {
        if (rows.isEmpty()) throw ApiException.notFound(what);
        return camel(rows.get(0));
    }

    public static long num(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }
}
