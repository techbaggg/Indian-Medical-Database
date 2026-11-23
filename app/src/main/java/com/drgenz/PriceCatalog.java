package com.drgenz;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Indian Medicine Prices module: read-only text files in assets/medicine_prices/ (prices_a.tsv ... prices_z.tsv,
 * prices__.tsv for names starting with a digit or symbol), one listing per line (see PriceFile). Search works offline.
 *
 * Every search reads the file(s) line by line and only builds a PriceItem for a line that matches, so a search over one
 * file takes a fraction of a second and over all files about a second or two, and nothing big is kept in memory.
 * Call from a background thread (MainActivity.priceExec does this). Never throws: on any problem it returns what it has (or null
 * where a partial answer would mislead).
 */
public final class PriceCatalog {
    public static final int COUNT = 256645;
    private static final String ROOT = "medicine_prices/";
    private static final String[] SHARDS = {"a","b","c","d","e","f","g","h","i","j","k","l","m","n","o","p","q","r","s","t","u","v","w","x","y","z","_"};

    private PriceCatalog() { }

    /** Sees each line of a file; returns false to stop reading that file. */
    private interface Lines { boolean line(String line); }

    private static void read(Context ctx, String shard, Lines v) throws IOException {
        try (InputStream in = ctx.getAssets().open(ROOT + "prices_" + shard + ".tsv");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16)) {
            String line;
            while ((line = r.readLine()) != null) if (!v.line(line)) break;
        }
    }

    private static String[] words(String query) {
        List<String> t = PriceLogic.tokens(query);
        return t.toArray(new String[0]);
    }

    /** Fast search: only the file of the query's first letter (names starting like the query). Best match first. */
    public static List<PriceItem> search(Context ctx, String query, String form, double maxPrice, int cap) {
        final PriceLogic.Collector c = new PriceLogic.Collector(query, form, maxPrice, false, cap);
        final String[] w = words(query);
        try {
            read(ctx, PriceLogic.shardFor(query), line -> {
                if (PriceFile.nameHas(line, w)) {
                    PriceItem it = PriceFile.parse(line);
                    if (it != null) c.offer(it);
                }
                return !c.full();
            });
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price search failed", t);
        }
        return c.results();
    }

    /**
     * Search over every letter, also matching the ingredients. Returns null when the scan did not finish
     * (cancelled, or a file could not be read), so a partial list is never shown as if it were the whole answer.
     */
    public static List<PriceItem> searchAll(Context ctx, String query, String form, double maxPrice, int cap, final AtomicBoolean cancel) {
        final PriceLogic.Collector c = new PriceLogic.Collector(query, form, maxPrice, true, cap);
        final String[] w = words(query);
        try {
            for (String s : SHARDS) {
                if (cancel != null && cancel.get()) return null;
                read(ctx, s, line -> {
                    if (PriceFile.nameOrCompositionHas(line.toLowerCase(Locale.ROOT), w)) {
                        PriceItem it = PriceFile.parse(line);
                        if (it != null) c.offer(it);
                    }
                    return true;
                });
            }
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price searchAll failed", t);
            return null;
        }
        return c.results();
    }

    /** How many listings carry exactly this name, and their lowest and highest price (reads the one file of that letter). */
    public static double[] sameName(Context ctx, PriceItem it) {
        final String key = it.key;
        final int[] n = {0}; final double[] lo = {Double.MAX_VALUE}, hi = {0};
        try {
            read(ctx, PriceLogic.shardFor(it.name), line -> {
                if (PriceFile.keyIs(line, key)) {
                    PriceItem o = PriceFile.parse(line);
                    if (o != null) { n[0]++; lo[0] = Math.min(lo[0], o.mrp); hi[0] = Math.max(hi[0], o.mrp); }
                }
                return true;
            });
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price sameName failed", t);
        }
        return n[0] == 0 ? new double[]{1, it.mrp, it.mrp} : new double[]{n[0], lo[0], hi[0]};
    }

    /**
     * Finds the listings of the given names (normalised with PriceLogic.norm) in one pass; only the files whose letter occurs
     * among the names are read. Returns null when the scan did not finish.
     */
    public static Map<String, List<PriceItem>> lookup(Context ctx, final Set<String> keys, AtomicBoolean cancel) {
        final Map<String, List<PriceItem>> out = new HashMap<>();
        final Set<String> shards = new HashSet<>();
        for (String k : keys) shards.add(PriceLogic.shardFor(k));
        try {
            for (String s : SHARDS) {
                if (!shards.contains(s)) continue;
                if (cancel != null && cancel.get()) return null;
                read(ctx, s, line -> {
                    String k = PriceFile.key(line);
                    if (!k.isEmpty() && keys.contains(k)) {
                        PriceItem it = PriceFile.parse(line);
                        if (it != null) {
                            List<PriceItem> l = out.get(k);
                            if (l == null) { l = new ArrayList<>(2); out.put(k, l); }
                            l.add(it);
                        }
                    }
                    return true;
                });
            }
            return out;
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price searchAll failed", t);
            return null;
        }
    }

    /** Listings with the same ingredients, form and a lower price (see PriceLogic.CheaperFinder). Reads every file; null when the scan did not finish. */
    public static PriceLogic.CheaperFinder cheaper(Context ctx, PriceItem ref, AtomicBoolean cancel) {
        final PriceLogic.CheaperFinder f = new PriceLogic.CheaperFinder(ref);
        if (!f.possible()) return f;
        final String comp = ref.compKey;
        try {
            for (String s : SHARDS) {
                if (cancel != null && cancel.get()) return null;
                read(ctx, s, line -> {
                    if (PriceFile.compositionIs(line, comp)) {
                        PriceItem it = PriceFile.parse(line);
                        if (it != null) f.offer(it);
                    }
                    return true;
                });
            }
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price searchAll failed", t);
            return null;
        }
        return f;
    }

    // ---------------------------------------------------------------- spelling tolerance for ingredients
    private static Map<String, Integer> vocabulary;

    /** Ingredient words of the price list with how often they occur (assets/medicine_prices/ingredients.txt), read once. */
    private static synchronized Map<String, Integer> vocabulary(Context ctx) {
        if (vocabulary != null) return vocabulary;
        Map<String, Integer> v = new HashMap<>();
        try (InputStream in = ctx.getAssets().open(ROOT + "ingredients.txt");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int sp = line.indexOf(' ');
                if (sp > 0) { try { v.put(line.substring(0, sp), Integer.parseInt(line.substring(sp + 1).trim())); } catch (NumberFormatException ignored) { } }
            }
        } catch (Throwable t) {
            Log.w("DrGenZ", "Price vocabulary failed", t);
        }
        vocabulary = v;
        return v;
    }

    /**
     * Like searchAll, and when that finds fewer than 10 medicines it also searches the closest known spelling of the ingredient
     * (so "amoxicillin" also finds the listings that say "amoxycillin"). Tablets and capsules first. Null when the scan did not finish.
     */
    public static List<PriceItem> searchAllSmart(Context ctx, String query, String form, double maxPrice, int cap, AtomicBoolean cancel) {
        List<PriceItem> first = searchAll(ctx, query, form, maxPrice, cap, cancel);
        if (first == null || first.size() >= 10) return first;
        String alt = Spelling.alternative(query, vocabulary(ctx));
        if (alt == null) return first;
        List<PriceItem> second = searchAll(ctx, alt, form, maxPrice, cap, cancel);
        if (second == null) return first;
        List<PriceItem> merged = new ArrayList<>(first);
        Set<String> seen = new HashSet<>();
        for (PriceItem it : first) seen.add(it.key + "|" + it.maker + "|" + it.pack + "|" + it.mrp);
        for (PriceItem it : second) if (seen.add(it.key + "|" + it.maker + "|" + it.pack + "|" + it.mrp)) merged.add(it);
        return MedOrder.tabletsFirst(merged, it -> it.name + " " + it.pack);
    }
}
