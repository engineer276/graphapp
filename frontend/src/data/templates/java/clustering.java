import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Solution {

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

    static class UF {
        Map<String, String> parent = new HashMap<>();
        UF(List<String> verts) { for (String v : verts) parent.put(v, v); }
        String find(String x) {
            String p = parent.get(x);
            if (!p.equals(x)) { String r = find(p); parent.put(x, r); return r; }
            return x;
        }
        void union(String a, String b) { parent.put(find(a), find(b)); }
    }

    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, Object> g = new P(input).object();
        List<String> verts = strList(g, "vertices");

        UF uf = new UF(verts);
        for (Map<String, Object> e : edgeList(g)) {
            uf.union(String.valueOf(e.get("from")), String.valueOf(e.get("to")));
        }

        // group by root; iterate vertices sorted for stable cluster content
        List<String> sortedVerts = new ArrayList<>(verts);
        Collections.sort(sortedVerts);
        Map<String, List<String>> groups = new TreeMap<>();
        for (String v : sortedVerts) groups.computeIfAbsent(uf.find(v), k -> new ArrayList<>()).add(v);

        List<List<String>> clusterList = new ArrayList<>(groups.values());
        clusterList.sort((a, b) -> {
            int c = Integer.compare(b.size(), a.size());
            return c != 0 ? c : a.get(0).compareTo(b.get(0));
        });

        StringBuilder clusters = new StringBuilder("[");
        boolean first = true;
        for (List<String> cl : clusterList) {
            if (!first) clusters.append(',');
            first = false;
            StringBuilder ca = new StringBuilder("[");
            boolean f2 = true;
            for (String v : cl) { if (!f2) ca.append(','); f2 = false; ca.append(q(v)); }
            ca.append(']');
            clusters.append(ca);
        }
        clusters.append(']');

        StringBuilder sizes = new StringBuilder("[");
        first = true;
        for (List<String> cl : clusterList) { if (!first) sizes.append(','); first = false; sizes.append(cl.size()); }
        sizes.append(']');

        System.out.println("{\"clusters\":" + clusters + ",\"numClusters\":" + clusterList.size()
                + ",\"sizes\":" + sizes + "}");
    }
}