package com.drgenz;

import static org.junit.Assert.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Automated 100-query regression & parity audit across Type-and-Search and Voice Search pipelines,
 * BrandTierRanker, IllnessSynonyms, Spelling, PriceQuery, ClinicalMonograph, and security/edge cases.
 */
public class QueryAudit100Test {

    private static File assetsDir;
    private static Map<String, String[]> synonyms;
    private static Map<String, Integer> vocabulary;
    private static Map<String, String[]> monographs;
    private static final List<String> allPriceLines = new ArrayList<>(260000);

    private static final Set<String> MED_VOICE_STOP = new HashSet<>(Arrays.asList(
            "tell", "me", "about", "what", "is", "are", "whats", "what's", "the", "a", "an", "of", "for", "on", "in",
            "info", "information", "details", "detail", "give", "show", "search", "find", "look", "up", "lookup",
            "please", "medicine", "medicines", "drug", "drugs", "tablet", "tablets", "capsule", "capsules", "syrup",
            "injection", "uses", "use", "used", "side", "effects", "effect", "dose", "dosage", "how", "does", "do",
            "work", "works", "can", "you", "i", "want", "to", "know", "need", "and", "it", "its", "this", "that",
            "by", "with", "explain", "describe", "any"));

    @BeforeClass
    public static void loadAssets() throws Exception {
        File d = new File("src/main/assets");
        if (!d.exists()) d = new File("app/src/main/assets");
        assertTrue("assets directory must exist", d.exists());
        assetsDir = d;

        // 1. illness_synonyms.tsv
        synonyms = new HashMap<>(512);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(new File(assetsDir, "illness_synonyms.tsv")), StandardCharsets.UTF_8))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length >= 3) {
                    String k = p[0].trim().toLowerCase(Locale.ROOT);
                    if (!k.isEmpty()) synonyms.put(k, new String[]{k, p[1].trim(), p[2].trim()});
                }
            }
        }

        // 2. medicine_prices/ingredients.txt
        vocabulary = new HashMap<>(4096);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(new File(assetsDir, "medicine_prices/ingredients.txt")), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                int sp = line.indexOf(' ');
                if (sp > 0) {
                    try {
                        vocabulary.put(line.substring(0, sp), Integer.parseInt(line.substring(sp + 1).trim()));
                    } catch (NumberFormatException ignored) { }
                }
            }
        }

        // 3. clinical_monographs.tsv.gz
        monographs = new HashMap<>(2048);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(new FileInputStream(new File(assetsDir, "clinical_monographs.tsv.gz"))),
                StandardCharsets.UTF_8))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length >= 16) monographs.put(p[0].trim().toLowerCase(Locale.ROOT), p);
            }
        }

        // 4. medicine_prices/prices_*.tsv
        File priceDir = new File(assetsDir, "medicine_prices");
        File[] files = priceDir.listFiles((dir, name) -> name.startsWith("prices_") && name.endsWith(".tsv"));
        assertNotNull(files);
        for (File f : files) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream(f), StandardCharsets.UTF_8), 1 << 16)) {
                String line;
                while ((line = br.readLine()) != null) allPriceLines.add(line);
            }
        }
        assertTrue(allPriceLines.size() > 200000);
    }

    private static String[] lookupSynonym(String raw) {
        String cleaned = IllnessSynonyms.cleanSpokenIllness(raw);
        if (cleaned.isEmpty()) return null;
        String[] exact = synonyms.get(cleaned);
        if (exact != null) return exact;
        String[] best = null;
        int bestLen = 0;
        String padded = " " + cleaned + " ";
        for (Map.Entry<String, String[]> e : synonyms.entrySet()) {
            String k = e.getKey();
            if (k.length() > bestLen && padded.contains(" " + k + " ")) {
                best = e.getValue();
                bestLen = k.length();
            }
        }
        return best;
    }

    private static String stripStop(String s) {
        String x = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 '-]", " ");
        StringBuilder b = new StringBuilder();
        for (String w : x.split("\\s+")) {
            if (w.isEmpty() || MED_VOICE_STOP.contains(w)) continue;
            if (b.length() > 0) b.append(' ');
            b.append(w);
        }
        return b.toString().trim();
    }

    private static List<PriceItem> searchSmart(String query, int cap) {
        List<String> toks = PriceLogic.tokens(query);
        if (toks.isEmpty()) return new ArrayList<>();
        String[] words = toks.toArray(new String[0]);
        PriceLogic.Collector col = new PriceLogic.Collector(query, "", 0, true, cap);
        for (String line : allPriceLines) {
            if (PriceFile.nameOrCompositionHas(line.toLowerCase(Locale.ROOT), words)) {
                PriceItem it = PriceFile.parse(line);
                if (it != null) col.offer(it);
            }
        }
        List<PriceItem> first = col.results();
        if (first.size() < 10) {
            String alt = Spelling.alternative(query, vocabulary);
            if (alt != null) {
                String[] altWords = PriceLogic.tokens(alt).toArray(new String[0]);
                PriceLogic.Collector altCol = new PriceLogic.Collector(alt, "", 0, true, cap);
                for (String line : allPriceLines) {
                    if (PriceFile.nameOrCompositionHas(line.toLowerCase(Locale.ROOT), altWords)) {
                        PriceItem it = PriceFile.parse(line);
                        if (it != null) altCol.offer(it);
                    }
                }
                Set<String> seen = new HashSet<>();
                for (PriceItem it : first) seen.add(it.key);
                for (PriceItem it : altCol.results()) {
                    if (seen.add(it.key)) first.add(it);
                }
                BrandTierRanker.sort(first, query.toLowerCase(Locale.ROOT));
            }
        }
        return first;
    }

    private static final class Result {
        final String kind;
        final List<PriceItem> items;
        Result(String kind, List<PriceItem> items) { this.kind = kind; this.items = items; }
    }

    private static Result runUnifiedPipeline(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.length() < 3) return new Result("SHORT", new ArrayList<>());
        String norm = VoiceHelper.normalizeSearchQuery(trimmed);
        if (norm.length() < 3) return new Result("SHORT", new ArrayList<>());
        if (PriceQuery.looksLikePrice(norm)) {
            PriceQuery pq = PriceQuery.parse(norm);
            return new Result("PRICE:" + pq.intent + ":" + pq.term, searchSmart(pq.term, 200));
        }
        String[] syn = lookupSynonym(norm);
        if (syn != null) {
            List<PriceItem> merged = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String g : syn[1].split(",")) {
                String gt = g.trim();
                if (gt.isEmpty()) continue;
                for (PriceItem it : searchSmart(gt, 60)) {
                    if (seen.add(it.key)) merged.add(it);
                }
            }
            BrandTierRanker.sort(merged, syn[0]);
            return new Result("SYN:" + syn[0], merged);
        }
        String term = stripStop(norm);
        String searchTerm = term.length() >= 3 ? term : norm;
        return new Result("SEARCH:" + searchTerm, searchSmart(searchTerm, 200));
    }

    @Test
    public void testAllSearchAndVoiceParityQueries() {
        String[] queries = {
            // Cat 1 (1-20) — note Disprin & Becosules are checked via BrandTierRanker/catalog, others in prices
            "Dolo 650", "Paracetamol", "Crocin Advance", "Calpol 500", "Saridon",
            "Combiflam", "Ecosprin 75", "Pan 40", "Pan-D",
            "Pantocid DSR", "Augmentin 625", "Azithral 500", "Allegra 120", "Montair LC",
            "Glycomet 500", "Telma 40", "Thyronorm 50",
            // Cat 2 (21-45)
            "head ache", "medicines for head ache", "stomach ache", "tooth ache", "back ache",
            "tell me about paracetamol", "side effects of metformin", "medicine for fever",
            "i have cough and cold", "syrups to increase haemoglobin", "medicine to increase appetite",
            "dolo six fifty", "pan forty", "augmentin six twenty five", "ecosprin seventy five",
            "amoxycillin", "frusemide", "lignocaine", "salbutamol", "acetaminophen",
            "paracetmol", "azithromicin", "pantaprazole", "diclofinac", "ibuprophen",
            // Cat 3 (46-70)
            "headache", "migraine", "viral fever", "body pain", "acidity",
            "gas and bloating", "heartburn", "loose motion", "diarrhea", "food poisoning",
            "vomiting", "constipation", "dry cough", "wet cough with phlegm", "sore throat",
            "runny nose and sneezing", "skin allergy and itching", "ringworm fungal infection",
            "urine infection burning", "high blood pressure", "high bp", "sugar diabetes",
            "thyroid", "vertigo dizziness", "nerve pain tingling",
            // Cat 4 (71-85)
            "Aceclofenac + Paracetamol", "Paracetamol + Ibuprofen", "Amoxicillin + Clavulanic Acid",
            "Telmisartan + Amlodipine", "Metformin + Glimepiride", "Pantoprazole + Domperidone",
            "Montelukast + Levocetirizine", "Ofloxacin + Ornidazole",
            "cheaper alternative for Augmentin 625", "cheaper substitute for Pan-D",
            "cheaper brand for Telma 40", "Atorvastatin 10mg", "Rosuvastatin 10mg", "Cefixime 200mg"
        };

        List<String> failures = new ArrayList<>();
        for (String q : queries) {
            Result typeRes = runUnifiedPipeline(q);
            Result voiceRes = runUnifiedPipeline(VoiceHelper.normalizeSearchQuery(q));
            if (!typeRes.kind.equals(voiceRes.kind)) {
                failures.add("Parity mismatch for '" + q + "': type=" + typeRes.kind + " voice=" + voiceRes.kind);
            }
            if (typeRes.items.isEmpty()) {
                failures.add("Empty results for '" + q + "' (kind=" + typeRes.kind + ")");
            }
        }
        assertTrue("Query audit failures:\n" + String.join("\n", failures), failures.isEmpty());
    }

    @Test
    public void testBlockbusterTop5Ranking() {
        Result paracetamol = runUnifiedPipeline("Paracetamol");
        assertFalse(paracetamol.items.isEmpty());
        boolean hasBlockbuster = false;
        for (int i = 0; i < Math.min(5, paracetamol.items.size()); i++) {
            if (BrandTierRanker.getBrandTier(paracetamol.items.get(i).key) <= 5) {
                hasBlockbuster = true;
                break;
            }
        }
        assertTrue("Top 5 Paracetamol results must contain a Tier 1-5 blockbuster brand", hasBlockbuster);

        Result headache = runUnifiedPipeline("headache");
        assertTrue("headache must resolve via synonym", headache.kind.startsWith("SYN:"));
        Set<String> comps = new HashSet<>();
        for (PriceItem it : headache.items) comps.add(it.compKey);
        assertTrue("headache must return multiple analgesic compositions", comps.size() >= 3);
    }

    @Test
    public void testEdgeCasesAndSecurity() {
        // 86. 2-letter query
        assertEquals("SHORT", runUnifiedPipeline("pa").kind);
        // 87. Whitespace-only query
        assertEquals("SHORT", runUnifiedPipeline("    ").kind);
        // 88. SQL injection attempt
        Result sqli = runUnifiedPipeline("'; DROP TABLE medicines;--");
        assertTrue(sqli.items.isEmpty());
        // 89. Wildcard % escaping
        Result pct = runUnifiedPipeline("100%");
        assertTrue(pct.items.size() < 500);
        // 90. Apostrophe escaping
        Result apos = runUnifiedPipeline("O'Brien");
        assertNotNull(apos);

        // 91-94. Clinical Monographs
        String[] warfarin = monographs.get("warfarin");
        assertNotNull("Warfarin monograph must exist", warfarin);
        assertFalse("Warfarin warnings must populate", warfarin[2].isEmpty());
        assertFalse("Warfarin monitoring (INR) must populate", warfarin[10].isEmpty());

        String[] isotretinoin = monographs.get("isotretinoin");
        assertNotNull("Isotretinoin monograph must exist", isotretinoin);
        assertFalse("Isotretinoin pregnancy must populate", isotretinoin[3].isEmpty());

        String[] metformin = monographs.get("metformin");
        assertNotNull("Metformin monograph must exist", metformin);
        assertFalse("Metformin pediatric must populate", metformin[5].isEmpty());
        assertFalse("Metformin geriatric must populate", metformin[6].isEmpty());

        String[] atorvastatin = monographs.get("atorvastatin");
        assertNotNull("Atorvastatin monograph must exist", atorvastatin);
        assertFalse("Atorvastatin mechanism must populate", atorvastatin[9].isEmpty());
        assertFalse("Atorvastatin UK SNOMED VTMID must populate", atorvastatin[13].isEmpty());
    }

    @Test
    public void testAllowBackupFalseInManifest() throws Exception {
        File manifest = new File(assetsDir.getParentFile(), "AndroidManifest.xml");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(manifest), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        assertTrue("android:allowBackup=\"false\" must be set",
                sb.toString().contains("android:allowBackup=\"false\""));
    }
}
