package com.drgenz;

import java.util.Locale;

/**
 * One line of a price file (assets/medicine_prices/prices_a.tsv ...):
 * {@code key TAB name TAB mrp TAB pack TAB rx TAB maker TAB composition}, always seven columns, sorted by key.
 * The key is the lower-case name (PriceLogic.norm). Pure Java (unit-tested).
 *
 * The helpers look at the raw line first (no objects are created), so a search over a whole file only builds a PriceItem
 * for the few lines that match. That is what keeps the price screens fast on a phone.
 */
public final class PriceFile {
    private PriceFile() { }

    /** The whole line as a PriceItem, or null when the line is damaged. */
    public static PriceItem parse(String line) {
        String[] f = line.split("\t", -1);
        if (f.length < 7) return null;
        double mrp;
        try { mrp = Double.parseDouble(f[2]); } catch (NumberFormatException e) { return null; }
        if (mrp < 0 || Double.isNaN(mrp)) return null;
        return new PriceItem(f[0], f[1], mrp, f[3], "1".equals(f[4]), f[5], f[6]);
    }

    /** The key (lower-case name) of a line, or "" when the line has no tab. */
    public static String key(String line) {
        int e = line.indexOf('\t');
        return e < 0 ? "" : line.substring(0, e);
    }

    /** True when every word occurs inside the key (the name) of the line. {@code words} must be lower case. */
    public static boolean nameHas(String line, String[] words) {
        int e = line.indexOf('\t');
        if (e <= 0 || words.length == 0) return false;
        for (String w : words) {
            int i = line.indexOf(w);
            if (i < 0 || i + w.length() > e) return false;      // the first occurrence is in the key if the word is in the key at all
        }
        return true;
    }

    /** True when every word occurs in the name or in the composition. {@code lowerLine} is the line in lower case. */
    public static boolean nameOrCompositionHas(String lowerLine, String[] words) {
        int e = lowerLine.indexOf('\t'), last = lowerLine.lastIndexOf('\t');
        if (e <= 0 || last <= e || words.length == 0) return false;
        for (String w : words) {
            int i = lowerLine.indexOf(w);
            boolean inName = i >= 0 && i + w.length() <= e;
            if (!inName && lowerLine.indexOf(w, last + 1) < 0) return false;
        }
        return true;
    }

    /** True when the composition column of the line equals {@code compositionKey} (lower case), ignoring case. Empty never matches. */
    public static boolean compositionIs(String line, String compositionKey) {
        if (compositionKey.isEmpty()) return false;
        int last = line.lastIndexOf('\t');
        return last >= 0 && line.length() - last - 1 == compositionKey.length()
                && line.regionMatches(true, last + 1, compositionKey, 0, compositionKey.length());
    }

    /** True when the key of the line is exactly {@code key}. */
    public static boolean keyIs(String line, String key) {
        int n = key.length();
        return line.length() > n && line.charAt(n) == '\t' && line.startsWith(key);
    }

    /** One line for a file (used by the data tool and the tests); tabs and line breaks inside fields become spaces. */
    public static String format(String name, double mrp, String pack, boolean rx, String maker, String composition) {
        String n = clean(name);
        return PriceLogic.norm(n) + '\t' + n + '\t' + String.format(Locale.ROOT, "%.2f", mrp) + '\t' + clean(pack) + '\t' + (rx ? "1" : "0")
                + '\t' + clean(maker) + '\t' + clean(composition);
    }

    private static String clean(String s) { return s == null ? "" : s.replaceAll("[\\t\\r\\n]+", " ").trim(); }
}
