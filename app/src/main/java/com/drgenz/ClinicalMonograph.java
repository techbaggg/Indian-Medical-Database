package com.drgenz;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * Supplemental ingredient-level clinical reference (FDA label sections + UK NHS dm+d SNOMED VTMID,
 * standard routes, and standard forms).
 *
 * Retained Indian database records (brand names, MRP, pack size, uses, Indian FDCs) are never overwritten;
 * this class only supplies missing clinical details keyed by normalized active ingredient.
 */
public final class ClinicalMonograph {
    private static final String ASSET_NAME = "clinical_monographs.tsv.gz";
    private static volatile Map<String, Entry> cache;
    private static final Object LOCK = new Object();

    private static final Set<String> SALT_SUFFIXES = new HashSet<>(Arrays.asList(
            "hydrochloride", "hcl", "sodium", "potassium", "calcium", "magnesium",
            "sulfate", "sulphate", "maleate", "tartrate", "fumarate", "succinate",
            "citrate", "phosphate", "acetate", "benzoate", "bromide", "chloride",
            "nitrate", "mesylate", "besylate", "tosylate", "gluconate", "lactate",
            "valerate", "propionate", "dipropionate", "acetonide", "furoate",
            "monohydrate", "dihydrate", "trihydrate", "anhydrous", "usp", "ip", "bp",
            "disodium", "hemisuccinate", "hydrate", "tablet", "tablets", "capsule",
            "capsules", "syrup", "injection", "drops", "cream", "ointment", "gel", "suspension"
    ));

    private static final Map<String, String> ALIASES = new HashMap<>();
    static {
        ALIASES.put("acetaminophen", "paracetamol");
        ALIASES.put("albuterol", "salbutamol");
        ALIASES.put("amoxicillin", "amoxycillin");
        ALIASES.put("epinephrine", "adrenaline");
        ALIASES.put("norepinephrine", "noradrenaline");
        ALIASES.put("lidocaine", "lignocaine");
        ALIASES.put("furosemide", "frusemide");
        ALIASES.put("glyburide", "glibenclamide");
        ALIASES.put("meperidine", "pethidine");
        ALIASES.put("levothyroxine", "thyroxine");
    }

    private ClinicalMonograph() { }

    public static final class Entry {
        public final String key;
        public final String dosage;
        public final String warnings;
        public final String pregnancy;
        public final String nursingMothers;
        public final String pediatricUse;
        public final String geriatricUse;
        public final String interactions;
        public final String overdosage;
        public final String mechanism;
        public final String monitoring;
        public final String sideEffects;
        public final String fdaIndications;
        public final String snomedVtmid;
        public final String standardRoutes;
        public final String standardForms;

        public Entry(String key, String dosage, String warnings, String pregnancy, String nursingMothers,
                     String pediatricUse, String geriatricUse, String interactions, String overdosage,
                     String mechanism, String monitoring, String sideEffects, String fdaIndications,
                     String snomedVtmid, String standardRoutes, String standardForms) {
            this.key = key;
            this.dosage = dosage;
            this.warnings = warnings;
            this.pregnancy = pregnancy;
            this.nursingMothers = nursingMothers;
            this.pediatricUse = pediatricUse;
            this.geriatricUse = geriatricUse;
            this.interactions = interactions;
            this.overdosage = overdosage;
            this.mechanism = mechanism;
            this.monitoring = monitoring;
            this.sideEffects = sideEffects;
            this.fdaIndications = fdaIndications;
            this.snomedVtmid = snomedVtmid;
            this.standardRoutes = standardRoutes;
            this.standardForms = standardForms;
        }
    }

    private static String col(String[] p, int idx) {
        return idx < p.length ? p[idx].trim() : "";
    }

    private static Map<String, Entry> load(Context ctx) {
        Map<String, Entry> m = cache;
        if (m != null) return m;
        synchronized (LOCK) {
            if (cache != null) return cache;
            Map<String, Entry> map = new HashMap<>(2048);
            if (ctx != null) {
                try (InputStream raw = ctx.getAssets().open(ASSET_NAME);
                     GZIPInputStream gz = new GZIPInputStream(raw);
                     BufferedReader br = new BufferedReader(new InputStreamReader(gz, StandardCharsets.UTF_8))) {
                    String line = br.readLine(); // header
                    while ((line = br.readLine()) != null) {
                        String[] p = line.split("\t", -1);
                        if (p.length < 2) continue;
                        String k = p[0].trim().toLowerCase(Locale.ROOT);
                        if (!k.isEmpty()) {
                            map.put(k, new Entry(
                                    k, col(p, 1), col(p, 2), col(p, 3), col(p, 4),
                                    col(p, 5), col(p, 6), col(p, 7), col(p, 8),
                                    col(p, 9), col(p, 10), col(p, 11), col(p, 12),
                                    col(p, 13), col(p, 14), col(p, 15)
                            ));
                        }
                    }
                } catch (Throwable ignored) { }
            }
            cache = map;
            return map;
        }
    }

    static String normalizeSaltToken(String raw) {
        if (raw == null) return "";
        String noParens = raw.replaceAll("\\([^)]*\\)", " ");
        String cleaned = noParens.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\b\\d+(?:\\.\\d+)?\\s*(?:mg|mcg|ug|g|gm|ml|iu|%|w/w|w/v)?\\b", " ");
        StringBuilder b = new StringBuilder();
        for (String w : cleaned.trim().split("\\s+")) {
            if (w.isEmpty() || SALT_SUFFIXES.contains(w)) continue;
            if (b.length() > 0) b.append(' ');
            b.append(ALIASES.getOrDefault(w, w));
        }
        return b.toString().trim();
    }

    public static List<Entry> lookupForMedicine(Context ctx, String composition, String name) {
        if (ctx == null) return Collections.emptyList();
        Map<String, Entry> map = load(ctx);
        if (map.isEmpty()) return Collections.emptyList();

        Map<String, Entry> found = new LinkedHashMap<>();
        String src = (composition != null && !composition.trim().isEmpty()) ? composition : name;
        if (src == null || src.trim().isEmpty()) return Collections.emptyList();

        for (String part : src.split("\\+|,|/|;")) {
            String norm = normalizeSaltToken(part);
            if (norm.isEmpty()) continue;
            Entry e = map.get(norm);
            if (e != null) {
                found.putIfAbsent(e.key, e);
            } else {
                for (String w : norm.split(" ")) {
                    if (w.length() >= 4) {
                        Entry ew = map.get(w);
                        if (ew != null) {
                            found.putIfAbsent(ew.key, ew);
                            break;
                        }
                    }
                }
            }
        }
        return new ArrayList<>(found.values());
    }
}
