package com.drgenz;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lightweight 200+ everyday Indian primary-care symptom/illness synonym lookup table
 * backed by {@code assets/illness_synonyms.tsv}.
 */
public final class IllnessSynonyms {
    private static final String ASSET_NAME = "illness_synonyms.tsv";
    private static volatile Map<String, Match> cache;
    private static final Object LOCK = new Object();

    private IllnessSynonyms() { }

    public static final class Match {
        public final String keyword;
        public final String searchGeneric;
        public final String displayCategory;

        public Match(String keyword, String searchGeneric, String displayCategory) {
            this.keyword = keyword;
            this.searchGeneric = searchGeneric;
            this.displayCategory = displayCategory;
        }

        public String[] generics() {
            if (searchGeneric == null || searchGeneric.trim().isEmpty()) return new String[0];
            String[] raw = searchGeneric.split(",");
            java.util.List<String> out = new java.util.ArrayList<>(raw.length);
            for (String s : raw) {
                String t = s.trim();
                if (!t.isEmpty()) out.add(t);
            }
            return out.toArray(new String[0]);
        }
    }

    private static Map<String, Match> load(Context ctx) {
        Map<String, Match> m = cache;
        if (m != null) return m;
        synchronized (LOCK) {
            if (cache != null) return cache;
            Map<String, Match> map = new HashMap<>(512);
            if (ctx != null) {
                try (InputStream in = ctx.getAssets().open(ASSET_NAME);
                     BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line = br.readLine(); // header
                    while ((line = br.readLine()) != null) {
                        String[] p = line.split("\t", -1);
                        if (p.length < 3) continue;
                        String k = p[0].trim().toLowerCase(Locale.ROOT);
                        if (!k.isEmpty()) {
                            map.put(k, new Match(k, p[1].trim(), p[2].trim()));
                        }
                    }
                } catch (Throwable ignored) { }
            }
            cache = map;
            return map;
        }
    }

    public static String cleanSpokenIllness(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).trim()
                .replace("head ache", "headache")
                .replace("stomach ache", "stomachache")
                .replace("tooth ache", "toothache")
                .replace("back ache", "backache")
                .replace("heart burn", "heartburn")
                .replace("ring worm", "ringworm")
                .replace("haemoglobin", "hemoglobin")
                .replaceAll("^(?:tell me about|show me|find|search|give me|what are|what is)?\\s*(?:the\\s+)?(?:medicines?|medicine|tablets?|syrups?|tonics?|drugs?)\\s+(?:for|to|of|in)\\s+", "")
                .replaceAll("^(?:i have|i am having|suffering from|treatment of|cure for)\\s+", "")
                .replaceAll("[^a-z0-9\\s-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return s;
    }

    public static Match lookup(Context ctx, String rawQuery) {
        if (ctx == null || rawQuery == null) return null;
        Map<String, Match> map = load(ctx);
        if (map.isEmpty()) return null;

        String cleaned = cleanSpokenIllness(rawQuery);
        if (cleaned.isEmpty()) return null;

        Match exact = map.get(cleaned);
        if (exact != null) return exact;

        // Longest substring keyword match (so "severe back pain" or "urine infection" matches)
        Match best = null;
        int bestLen = 0;
        String padded = " " + cleaned + " ";
        for (Map.Entry<String, Match> e : map.entrySet()) {
            String k = e.getKey();
            if (k.length() > bestLen && padded.contains(" " + k + " ")) {
                best = e.getValue();
                bestLen = k.length();
            }
        }
        return best;
    }
}
