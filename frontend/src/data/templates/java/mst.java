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

    static double weightOf(Map<String, Object> e) {
        Object w = e.get("weight");
        return w instanceof Number n ? n.doubleValue() : 1.0;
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

    static class EdgeW implements Comparable<EdgeW> {
        String a, b; double w;
        EdgeW(String a, String b, double w) { this.a = a; this.b = b; this.w = w; }
        public int compareTo(EdgeW o) {
            int c = Double.compare(w, o.w);
            if (c != 0) return c;
            c = a.compareTo(o.a);
            return c != 0 ? c : b.compareTo(o.b);
        }
    }

    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, Object> g = new P(input).object();
        List<String> verts = strList(g, "vertices");

        List<EdgeW> elist = new ArrayList<>();
        for (Map<String, Object> e : edgeList(g)) {
            String a = String.valueOf(e.get("from"));
            String b = String.valueOf(e.get("to"));
            double w = weightOf(e);
            if (a.compareTo(b) > 0) { String t = a; a = b; b = t; }
            elist.add(new EdgeW(a, b, w));
        }
        Collections.sort(elist);

        UF uf = new UF(verts);
        StringBuilder mst = new StringBuilder("[");
        int cnt = 0;
        double total = 0;
        boolean first = true;
        for (EdgeW e : elist) {
            if (!uf.find(e.a).equals(uf.find(e.b))) {
                uf.union(e.a, e.b);
                if (!first) mst.append(',');
                first = false;
                mst.append("{\"from\":").append(q(e.a)).append(",\"to\":").append(q(e.b))
                   .append(",\"weight\":").append(num(e.w)).append('}');
                cnt++;
                total += e.w;
            }
        }
        mst.append(']');

        System.out.println("{\"mst\":" + mst + ",\"edgesInMST\":" + cnt
                + ",\"totalWeight\":" + num(total) + "}");
    }
}