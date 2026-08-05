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

    static String num(double d) {
        if (d == Math.rint(d) && !Double.isInfinite(d) && Math.abs(d) < 9.007199254740992E15)
            return String.valueOf((long) d);
        return Double.toString(d);
    }

    static Map<String, TreeSet<String>> adj;
    static List<List<String>> cliques;

    static void bronKerbosch(Set<String> r, TreeSet<String> p, TreeSet<String> x) {
        if (p.isEmpty() && x.isEmpty()) {
            List<String> sorted = new ArrayList<>(r);
            Collections.sort(sorted);
            cliques.add(sorted);
            return;
        }
        // pivot = vertex with most neighbors inside p; ties -> smallest label (sorted => deterministic)
        String pivot = null;
        int best = -1;
        for (String v : p) {
            int c = 0;
            for (String n : adj.get(v)) if (p.contains(n)) c++;
            if (c > best) { best = c; pivot = v; }
        }
        TreeSet<String> toVisit = new TreeSet<>(p);
        if (pivot != null) toVisit.removeAll(adj.get(pivot));
        for (String v : toVisit) {
            Set<String> r2 = new HashSet<>(r); r2.add(v);
            TreeSet<String> p2 = new TreeSet<>(p); p2.retainAll(adj.get(v));
            TreeSet<String> x2 = new TreeSet<>(x); x2.retainAll(adj.get(v));
            bronKerbosch(r2, p2, x2);
            p.remove(v);
            x.add(v);
        }
    }

    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, Object> g = new P(input).object();
        List<String> verts = strList(g, "vertices");

        adj = new HashMap<>();
        for (String v : verts) adj.put(v, new TreeSet<>());
        for (Map<String, Object> e : edgeList(g)) {
            String a = String.valueOf(e.get("from"));
            String b = String.valueOf(e.get("to"));
            adj.get(a).add(b);
            adj.get(b).add(a);
        }

        cliques = new ArrayList<>();
        bronKerbosch(new HashSet<>(), new TreeSet<>(verts), new TreeSet<>());

        List<String> maxClique = new ArrayList<>();
        for (List<String> c : cliques) if (c.size() > maxClique.size()) maxClique = c;

        StringBuilder all = new StringBuilder("[");
        boolean first = true;
        for (List<String> c : cliques) {
            if (!first) all.append(',');
            first = false;
            StringBuilder ca = new StringBuilder("[");
            boolean f2 = true;
            for (String v : c) { if (!f2) ca.append(','); f2 = false; ca.append(q(v)); }
            ca.append(']');
            all.append(ca);
        }
        all.append(']');

        StringBuilder mc = new StringBuilder("[");
        first = true;
        for (String v : maxClique) { if (!first) mc.append(','); first = false; mc.append(q(v)); }
        mc.append(']');

        System.out.println("{\"maxClique\":" + mc + ",\"size\":" + maxClique.size()
                + ",\"path\":" + mc + ",\"allMaximalCliques\":" + all + "}");
    }
}