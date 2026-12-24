package com.genaiacademy.domain;

import java.util.*;

/** RFC 4180 style CSV: quoted fields, doubled quotes, newlines inside quotes. */
public final class Csv {
    private Csv() {}

    /** First row is the header. Header names are lower-cased. */
    public static List<Map<String, String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        String s = text.startsWith("\uFEFF") ? text.substring(1) : text;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                if (c != '"') cell.append(c);
                else if (i + 1 < s.length() && s.charAt(i + 1) == '"') cell.append(s.charAt(++i));
                else quoted = false;
            } else if (c == '"' && cell.isEmpty()) quoted = true;
            else if (c == ',') { row.add(cell.toString()); cell.setLength(0); }
            else if (c == '\n') { row.add(cell.toString()); cell.setLength(0); rows.add(row); row = new ArrayList<>(); }
            else if (c != '\r') cell.append(c);
        }
        if (quoted) throw new IllegalArgumentException("CSV has an unclosed quote");
        if (!cell.isEmpty() || !row.isEmpty()) { row.add(cell.toString()); rows.add(row); }
        if (rows.isEmpty()) return List.of();

        List<String> header = rows.get(0).stream().map(h -> h.trim().toLowerCase(Locale.ROOT)).toList();
        List<Map<String, String>> out = new ArrayList<>();
        for (List<String> r : rows.subList(1, rows.size())) {
            if (r.stream().allMatch(String::isBlank)) continue;
            Map<String, String> map = new HashMap<>();
            for (int i = 0; i < header.size(); i++) map.put(header.get(i), i < r.size() ? r.get(i).trim() : "");
            out.add(map);
        }
        return out;
    }
}
