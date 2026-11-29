package com.drgenz;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline lookup for CDSCO Section 26A banned Fixed Dose Combinations (FDCs)
 * and major FDA/clinical drug-drug contraindications, keyed by normalized generic salt name.
 */
public final class BannedCombinations {
    private static final String ASSET_NAME = "banned_combinations.tsv";
    private static volatile Map<String, List<Rule>> cache;
    private static final Object LOCK = new Object();

    private BannedCombinations() { }

    public static final class Rule {
        public final String partner;
        public final String category;
        public final String reason;

        public Rule(String partner, String category, String reason) {
            this.partner = partner;
            this.category = category;
            this.reason = reason;
        }
    }

    public static final class PairResult {
        public final boolean hasConflict;
        public final String text;

        public PairResult(boolean hasConflict, String text) {
            this.hasConflict = hasConflict;
            this.text = text;
        }
    }

    static Map<String, List<Rule>> parseStream(InputStream in) {
        Map<String, List<Rule>> map = new HashMap<>(128);
        if (in == null) return map;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length < 4) continue;
                String s1 = normalizeSalt(p[0]);
                String s2 = normalizeSalt(p[1]);
                String cat = p[2].trim();
                String reason = p[3].trim();
                if (s1.isEmpty() || s2.isEmpty()) continue;
                addRule(map, s1, new Rule(s2, cat, reason));
                addRule(map, s2, new Rule(s1, cat, reason));
            }
        } catch (Throwable ignored) { }
        return map;
    }

    private static void addRule(Map<String, List<Rule>> map, String key, Rule r) {
        List<Rule> list = map.get(key);
        if (list == null) {
            list = new ArrayList<>(4);
            map.put(key, list);
        }
        for (Rule ex : list) {
            if (ex.partner.equals(r.partner) && ex.category.equals(r.category)) return;
        }
        list.add(r);
    }

    private static Map<String, List<Rule>> load(Context ctx) {
        Map<String, List<Rule>> m = cache;
        if (m != null) return m;
        synchronized (LOCK) {
            if (cache != null) return cache;
            Map<String, List<Rule>> map = Collections.emptyMap();
            if (ctx != null) {
                try (InputStream in = ctx.getAssets().open(ASSET_NAME)) {
                    map = parseStream(in);
                } catch (Throwable ignored) { }
            }
            cache = map;
            return map;
        }
    }

    static String normalizeSalt(String raw) {
        return ClinicalMonograph.normalizeSaltToken(raw);
    }

    public static List<String> extractSalts(String rawComposition) {
        List<String> list = new ArrayList<>();
        if (rawComposition == null || rawComposition.trim().isEmpty()) return list;
        for (String part : rawComposition.split("[+,/&;]")) {
            String norm = normalizeSalt(part);
            if (!norm.isEmpty() && !list.contains(norm)) list.add(norm);
        }
        return list;
    }

    static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder b = new StringBuilder(s.length());
        boolean up = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(up ? Character.toUpperCase(c) : c);
            up = (c == ' ' || c == '-');
        }
        return b.toString();
    }

    public static String getComboWarningText(Context ctx, String rawComposition) {
        return getComboWarningText(load(ctx), rawComposition);
    }

    static String getComboWarningText(Map<String, List<Rule>> map, String rawComposition) {
        if (map == null || map.isEmpty() || rawComposition == null || rawComposition.trim().isEmpty()) return "";
        List<String> salts = extractSalts(rawComposition);
        if (salts.isEmpty()) return "";

        Set<String> bannedPartners = new LinkedHashSet<>();
        for (String salt : salts) {
            List<Rule> rules = map.get(salt);
            if (rules == null) {
                for (String w : salt.split(" ")) {
                    if (w.length() >= 4 && map.containsKey(w)) {
                        rules = map.get(w);
                        break;
                    }
                }
            }
            if (rules == null) continue;
            for (Rule r : rules) {
                String label = "CDSCO_BANNED_FDC".equals(r.category) ? "Banned Combo" : "Do Not Combine";
                bannedPartners.add("• " + capitalize(r.partner) + " [" + label + ": " + r.reason + "]");
            }
        }
        if (bannedPartners.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        sb.append("**** WARNING: DO NOT TAKE WITH / BANNED COMBINATIONS ****\n");
        for (String item : bannedPartners) {
            sb.append(item).append("\n");
        }
        sb.append("**** Consult a physician before co-administering ****");
        return sb.toString().trim();
    }

    public static PairResult checkPairContradiction(Context ctx, String compA, String compB) {
        return checkPairContradiction(load(ctx), compA, compB);
    }

    static PairResult checkPairContradiction(Map<String, List<Rule>> map, String compA, String compB) {
        List<String> saltsA = extractSalts(compA);
        List<String> saltsB = extractSalts(compB);
        if (saltsA.isEmpty() || saltsB.isEmpty()) {
            return new PairResult(false, "Please enter valid medicine names or active ingredients for both Medicine A and Medicine B.");
        }

        Set<String> conflicts = new LinkedHashSet<>();
        for (String a : saltsA) {
            for (String b : saltsB) {
                if (a.equals(b)) {
                    conflicts.add("• Duplicate Active Ingredient: Both medicines contain " + capitalize(a) + " (risk of overdose).");
                    continue;
                }
                List<Rule> rules = map != null ? map.get(a) : null;
                if (rules != null) {
                    for (Rule r : rules) {
                        if (r.partner.equals(b) || b.contains(r.partner) || r.partner.contains(b)) {
                            String tag = "CDSCO_BANNED_FDC".equals(r.category) ? "CDSCO BANNED COMBO" : "CONTRAINDICATED";
                            conflicts.add("• " + capitalize(a) + " + " + capitalize(b) + " [" + tag + "]: " + r.reason);
                        }
                    }
                }
            }
        }

        if (conflicts.isEmpty()) {
            return new PairResult(false,
                    "No banned combination or major contraindication found in the local database between these two medicines.\n\n"
                    + "**** Always verify patient-specific allergies and clinical guidelines before prescribing ****");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("**** CONTRADICTION / BANNED COMBINATION DETECTED ****\n");
        for (String line : conflicts) {
            sb.append(line).append("\n");
        }
        sb.append("**** Do NOT co-administer without specialist clinical review ****");
        return new PairResult(true, sb.toString().trim());
    }
}
