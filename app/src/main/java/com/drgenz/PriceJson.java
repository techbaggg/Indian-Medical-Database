package com.drgenz;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads one shard of the price module, e.g.
 * {"v":1,"shard":"a","fields":[...],"items":[["A 13 Cream",55.31,"",1],["Azithral 500 Tablet",125.89,"strip of 5 tablets",1,"Alembic","Azithromycin (500mg)"]]}
 * Own small JSON reader (pure Java, no org.json) so it can be unit-tested on a computer. Malformed rows are skipped.
 */
public final class PriceJson {
    private PriceJson() { }

    public static List<PriceItem> parse(Reader in) throws IOException {
        StringBuilder sb = new StringBuilder(1 << 16);
        char[] buf = new char[1 << 15];
        int n;
        while ((n = in.read(buf)) > 0) sb.append(buf, 0, n);
        return parse(sb.toString());
    }

    @SuppressWarnings("unchecked")
    public static List<PriceItem> parse(String json) {
        List<PriceItem> out = new ArrayList<>();
        Object root;
        try { root = new P(json).value(); } catch (RuntimeException e) { return out; }
        if (!(root instanceof Map)) return out;
        Object items = ((Map<String, Object>) root).get("items");
        if (!(items instanceof List)) return out;
        for (Object o : (List<Object>) items) {
            if (!(o instanceof List)) continue;
            List<Object> r = (List<Object>) o;
            if (r.size() < 2 || !(r.get(0) instanceof String) || !(r.get(1) instanceof Double)) continue;
            double mrp = (Double) r.get(1);
            if (mrp < 0 || Double.isNaN(mrp)) continue;
            out.add(new PriceItem((String) r.get(0), mrp, str(r, 2), num(r, 3) != 0, str(r, 4), str(r, 5)));
        }
        return out;
    }

    private static String str(List<Object> r, int i) { return i < r.size() && r.get(i) instanceof String ? (String) r.get(i) : ""; }
    private static double num(List<Object> r, int i) { return i < r.size() && r.get(i) instanceof Double ? (Double) r.get(i) : 0; }

    /** Minimal recursive-descent JSON parser: objects, arrays, strings, numbers, true/false/null. */
    private static final class P {
        final String s; int i = 0;
        P(String s) { this.s = s; }

        void ws() { while (i < s.length() && s.charAt(i) <= ' ') i++; }
        RuntimeException err() { return new IllegalStateException("bad json at " + i); }

        Object value() {
            ws();
            if (i >= s.length()) throw err();
            char c = s.charAt(i);
            switch (c) {
                case '{': return object();
                case '[': return array();
                case '"': return string();
                case 't': expect("true"); return Boolean.TRUE;
                case 'f': expect("false"); return Boolean.FALSE;
                case 'n': expect("null"); return null;
                default: return number();
            }
        }

        void expect(String w) { if (!s.startsWith(w, i)) throw err(); i += w.length(); }

        Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
            while (true) {
                ws(); if (i >= s.length() || s.charAt(i) != '"') throw err();
                String k = string(); ws();
                if (i >= s.length() || s.charAt(i) != ':') throw err();
                i++; m.put(k, value()); ws();
                if (i >= s.length()) throw err();
                char c = s.charAt(i++);
                if (c == '}') return m;
                if (c != ',') throw err();
            }
        }

        List<Object> array() {
            List<Object> l = new ArrayList<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == ']') { i++; return l; }
            while (true) {
                l.add(value()); ws();
                if (i >= s.length()) throw err();
                char c = s.charAt(i++);
                if (c == ']') return l;
                if (c != ',') throw err();
            }
        }

        String string() {
            i++;                                   // opening quote
            StringBuilder b = null; int start = i;
            while (true) {
                if (i >= s.length()) throw err();
                char c = s.charAt(i);
                if (c == '"') { String r = b == null ? s.substring(start, i) : b.append(s, start, i).toString(); i++; return r; }
                if (c == '\\') {
                    if (b == null) b = new StringBuilder();
                    b.append(s, start, i); i++;
                    if (i >= s.length()) throw err();
                    char e = s.charAt(i++);
                    switch (e) {
                        case '"': b.append('"'); break;
                        case '\\': b.append('\\'); break;
                        case '/': b.append('/'); break;
                        case 'b': b.append('\b'); break;
                        case 'f': b.append('\f'); break;
                        case 'n': b.append('\n'); break;
                        case 'r': b.append('\r'); break;
                        case 't': b.append('\t'); break;
                        case 'u':
                            if (i + 4 > s.length()) throw err();
                            b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; break;
                        default: throw err();
                    }
                    start = i;
                } else i++;
            }
        }

        Double number() {
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw err();
            return Double.valueOf(s.substring(st, i));
        }
    }
}
