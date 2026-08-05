import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Solution {

    // ---------- minimal JSON parser (no external libs in sandbox) ----------
    static final class P {
        final String s; int i;
        P(String s) { this.s = s; i = 0; }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        void guard() { if (i >= s.length()) throw new RuntimeException("json: unexpected end"); }
        char peek() { ws(); guard(); return s.charAt(i); }
        void expect(char c) { ws(); guard(); if (s.charAt(i) != c) throw new RuntimeException("json: expected '" + c + "' at " + i); i++; }
        boolean tryCh(char c) { ws(); if (i < s.length() && s.charAt(i) == c) { i++; return true; } return false; }
        String str() {
            ws(); expect('"');
            StringBuilder b = new StringBuilder();
            while (i < s.length() && s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\' && i < s.length()) {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n' -> b.append('\n');
                        case 't' -> b.append('\t');
                        case 'r' -> b.append('\r');
                        case 'b' -> b.append('\b');
                        case 'f' -> b.append('\f');
                        case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                        default -> b.append(e);
                    }
                } else b.append(c);
            }
            expect('"');
            return b.toString();
        }
        double num() {
            ws();
            int st = i;
            if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.'
                    || s.charAt(i) == 'e' || s.charAt(i) == 'E' || s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
            return Double.parseDouble(s.substring(st, i));
        }
        Object value() {
            ws(); guard();
            char c = s.charAt(i);
            if (c == '"') return str();
            if (c == '[') return array();
            if (c == '{') return object();
            if (c == 't' || c == 'f') { boolean v = s.startsWith("true", i); i += v ? 4 : 5; return v; }
            if (c == 'n') { i += 4; return null; }
            return num();
        }
        List<Object> array() {
            expect('[');
            List<Object> a = new ArrayList<>();
            if (tryCh(']')) return a;
            while (true) {
                a.add(value());
                if (tryCh(']')) return a;
                expect(',');
            }
        }
        Map<String, Object> object() {
            expect('{');
            Map<String, Object> m = new LinkedHashMap<>();
            if (tryCh('}')) return m;
            while (true) {
                String k = str();
                expect(':');
                m.put(k, value());
                if (tryCh('}')) return m;
                expect(',');
            }
        }
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> edgeList(Map<String, Object> g) {
        List<Map<String, Object>> out = new ArrayList<>();
        Object v = g.get("edges");
        if (v instanceof List<?> l) for (Object o : l)
            if (o instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
        return out;
    }

    static List<String> strList(Map<String, Object> g, String key) {
        List<String> out = new ArrayList<>();
        Object v = g.get(key);
        if (v instanceof List<?> l) for (Object o : l) out.add(String.valueOf(o));
        return out;
    }

    static double weightOf(Map<String, Object> e) {
        Object w = e.get("weight");
        return w instanceof Number n ? n.doubleValue() : 1.0;
    }

    // ---------- output helpers (integral doubles print as ints: 1 not 1.0) ----------
    static String esc(String s) {
        if (s.indexOf('"') < 0 && s.indexOf('\\') < 0 && s.indexOf('\n') < 0
                && s.indexOf('\t') < 0 && s.indexOf('\r') < 0) return s;
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\t' -> b.append("\\t");
                case '\r' -> b.append("\\r");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    static String q(String s) { return "\"" + esc(s) + "\""; }

    static String num(double d) {
        if (d == Math.rint(d) && !Double.isInfinite(d) && Math.abs(d) < 9.007199254740992E15)
            return String.valueOf((long) d);
        return Double.toString(d);
    }

    // ---------- algorithm ----------
    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, Object> g = new P(input).object();

        List<String> verts = strList(g, "vertices");
        List<Map<String, Object>> edges = edgeList(g);
        String src = g.get("source") instanceof String s ? s : (verts.isEmpty() ? null : verts.get(0));
        String tgt = g.get("target") instanceof String s ? s : null;

        Map<String, Map<String, Double>> adj = new HashMap<>();
        for (String v : verts) adj.put(v, new HashMap<>());
        for (Map<String, Object> e : edges) {
            String a = String.valueOf(e.get("from"));
            String b = String.valueOf(e.get("to"));
            double w = weightOf(e);
            adj.get(a).put(b, w);
            adj.get(b).put(a, w);
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        for (String v : verts) dist.put(v, Double.POSITIVE_INFINITY);
        dist.put(src, 0.0);
        TreeSet<String> unvisited = new TreeSet<>(verts);
        while (!unvisited.isEmpty()) {
            String u = null;
            double ud = Double.POSITIVE_INFINITY;
            for (String v : unvisited) {
                double dv = dist.get(v);
                if (dv < ud) { ud = dv; u = v; }
            }
            if (u == null || dist.get(u) == Double.POSITIVE_INFINITY) break;
            unvisited.remove(u);
            for (Map.Entry<String, Double> en : adj.get(u).entrySet()) {
                double nd = dist.get(u) + en.getValue();
                if (nd < dist.get(en.getKey())) {
                    dist.put(en.getKey(), nd);
                    prev.put(en.getKey(), u);
                }
            }
        }

        String end;
        if (tgt != null && dist.get(tgt) != Double.POSITIVE_INFINITY) end = tgt;
        else {
            String best = null;
            double bd = -1;
            for (String v : verts) {
                double dv = dist.get(v);
                if (dv != Double.POSITIVE_INFINITY && dv > bd) { bd = dv; best = v; }
            }
            end = best != null ? best : src;
        }

        List<String> path = new ArrayList<>();
        if (dist.get(end) != Double.POSITIVE_INFINITY) {
            String cur = end;
            while (!cur.equals(src)) {
                path.add(cur);
                String pv = prev.get(cur);
                if (pv == null) { path.clear(); break; }
                cur = pv;
            }
            if (!path.isEmpty()) { path.add(src); Collections.reverse(path); }
        }
        double total = dist.get(end) != Double.POSITIVE_INFINITY ? dist.get(end) : 0.0;

        StringBuilder out = new StringBuilder("{\"distances\":{");
        boolean first = true;
        for (String v : verts) {
            if (!first) out.append(',');
            first = false;
            double dv = dist.get(v);
            out.append(q(v)).append(':').append(dv == Double.POSITIVE_INFINITY ? "-1" : num(dv));
        }
        out.append("},\"path\":[");
        first = true;
        for (String v : path) { if (!first) out.append(','); first = false; out.append(q(v)); }
        out.append("],\"source\":").append(q(src))
           .append(",\"target\":").append(tgt == null ? "null" : q(tgt))
           .append(",\"totalWeight\":").append(num(total))
           .append('}');
        System.out.println(out);
    }
}
