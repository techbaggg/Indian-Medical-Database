package com.drgenz;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * English Voice Assistant & TTS speech helper for Indian Medical Database.
 * Runs in pure English (English - India default with system English fallback).
 * Normalizes spoken generic medicine names, international drug salt variations
 * (e.g., US/EU acetaminophen -> paracetamol, albuterol -> salbutamol), and common symptoms,
 * and formats clinical audio readout for clear English pronunciation.
 */
public final class VoiceHelper {

    public static final String DEFAULT_LOCALE = "en-IN";
    private static final String PREFS_USAGE = "med_voice_usage";
    private static final int SEEDED_BASE_WEIGHT = 10;
    private static final int MAX_BIASING_WORDS = 100;
    private static final int MAX_STORED_USAGE_ENTRIES = 400;

    // Pre-seeded Day-1 Indian market leaders (generics + top brands) for Google Voice biasing (API 33+)
    private static final List<String> SEEDED_INDIAN_MEDS = Collections.unmodifiableList(Arrays.asList(
            // Fever & Pain
            "Paracetamol", "Dolo 650", "Dolo", "Calpol", "Crocin",
            "Aceclofenac", "Zerodol", "Diclofenac", "Voveran",
            "Ibuprofen", "Combiflam", "Brufen",
            // Antibiotics
            "Amoxycillin", "Amoxicillin", "Augmentin", "Clavam", "Moxikind-CV",
            "Azithromycin", "Azithral", "Cefixime", "Taxim-O", "Zifi",
            "Ciprofloxacin", "Ciplox",
            // Acidity & Gastro
            "Pantoprazole", "Pan 40", "Pan-D", "Pantocid",
            "Rabeprazole", "Razo", "Omeprazole", "Omez",
            "Domperidone", "Domstal", "Ondansetron", "Loperamide", "Dicyclomine",
            // Diabetes & Thyroid
            "Metformin", "Glycomet", "Obimet", "Glimepiride", "Amaryl",
            "Sitagliptin", "Janumet", "Levothyroxine", "Thyronorm",
            // Cardiac & Cholesterol
            "Atorvastatin", "Atorva", "Tonact", "Rosuvastatin", "Rosuvas",
            "Telmisartan", "Telma", "Amlodipine", "Amlodac", "Aspirin", "Ecosprin",
            // Allergy, Respiratory & Supplements
            "Cetirizine", "Cetzine", "Levocetirizine", "Xyzal",
            "Montelukast", "Montair", "Salbutamol", "Asthalin",
            "Shelcal", "Becosules", "Supradyn", "Zincovit"
    ));

    // Maps spoken symptoms & US/EU salt spellings -> Indian DB canonical terms
    private static final Map<String, String> ENGLISH_SYNONYM_MAP = new HashMap<>(128);

    static {
        // 1. US / European Drug Salt Variations -> Indian Pharmacopoeia (IP)
        ENGLISH_SYNONYM_MAP.put("acetaminophen", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("tylenol", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("albuterol", "salbutamol");
        ENGLISH_SYNONYM_MAP.put("amoxicillin", "amoxycillin");     // Indian TSVs use 'y'
        ENGLISH_SYNONYM_MAP.put("frusemide", "furosemide");        // Indian TSVs use 'furosemide'
        ENGLISH_SYNONYM_MAP.put("lignocaine", "lidocaine");        // Indian TSVs use 'lidocaine'
        ENGLISH_SYNONYM_MAP.put("amoxicilina", "amoxycillin");
        ENGLISH_SYNONYM_MAP.put("amoxicilline", "amoxycillin");
        ENGLISH_SYNONYM_MAP.put("ibuprofeno", "ibuprofen");
        ENGLISH_SYNONYM_MAP.put("ibuprofene", "ibuprofen");
        ENGLISH_SYNONYM_MAP.put("azitromicina", "azithromycin");
        ENGLISH_SYNONYM_MAP.put("azithromycine", "azithromycin");
        ENGLISH_SYNONYM_MAP.put("omeprazol", "omeprazole");
        ENGLISH_SYNONYM_MAP.put("pantoprazol", "pantoprazole");
        ENGLISH_SYNONYM_MAP.put("metformina", "metformin");
        ENGLISH_SYNONYM_MAP.put("metformine", "metformin");
        ENGLISH_SYNONYM_MAP.put("parasetamol", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("paratsetamol", "paracetamol");

        // 2. Common Spoken Symptoms -> Canonical Terms
        ENGLISH_SYNONYM_MAP.put("bukhar", "paracetamol");          // fever
        ENGLISH_SYNONYM_MAP.put("taap", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("jwaram", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("sar dard", "paracetamol");        // headache
        ENGLISH_SYNONYM_MAP.put("sir dard", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("sardard", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("sirdard", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("headache", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("acidity", "pantoprazole");
        ENGLISH_SYNONYM_MAP.put("gas", "pantoprazole");
        ENGLISH_SYNONYM_MAP.put("khansi", "cough");
        ENGLISH_SYNONYM_MAP.put("cough", "cough");
        ENGLISH_SYNONYM_MAP.put("sardi", "cetirizine");
        ENGLISH_SYNONYM_MAP.put("cold", "cetirizine");
        ENGLISH_SYNONYM_MAP.put("sugar", "metformin");
        ENGLISH_SYNONYM_MAP.put("diabetes", "metformin");
        ENGLISH_SYNONYM_MAP.put("bp", "telmisartan");
        ENGLISH_SYNONYM_MAP.put("blood pressure", "telmisartan");
        ENGLISH_SYNONYM_MAP.put("hypertension", "telmisartan");
        ENGLISH_SYNONYM_MAP.put("pet dard", "dicyclomine");
        ENGLISH_SYNONYM_MAP.put("stomach pain", "dicyclomine");
        ENGLISH_SYNONYM_MAP.put("stomach ache", "dicyclomine");
        ENGLISH_SYNONYM_MAP.put("vomiting", "ondansetron");
        ENGLISH_SYNONYM_MAP.put("ulti", "ondansetron");
        ENGLISH_SYNONYM_MAP.put("nausea", "ondansetron");
        ENGLISH_SYNONYM_MAP.put("loose motion", "loperamide");
        ENGLISH_SYNONYM_MAP.put("diarrhea", "loperamide");
        ENGLISH_SYNONYM_MAP.put("dast", "loperamide");
        ENGLISH_SYNONYM_MAP.put("fever", "fever");
        ENGLISH_SYNONYM_MAP.put("fiebre", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("fievre", "paracetamol");
        ENGLISH_SYNONYM_MAP.put("fieber", "paracetamol");
    }

    private VoiceHelper() {}

    private static final Map<String, String> SALT_ALIASES = new HashMap<>(32);
    static {
        SALT_ALIASES.put("acetaminophen", "paracetamol");
        SALT_ALIASES.put("tylenol", "paracetamol");
        SALT_ALIASES.put("albuterol", "salbutamol");
        SALT_ALIASES.put("amoxicillin", "amoxycillin");
        SALT_ALIASES.put("frusemide", "furosemide");
        SALT_ALIASES.put("lignocaine", "lidocaine");
        SALT_ALIASES.put("amoxicilina", "amoxycillin");
        SALT_ALIASES.put("amoxicilline", "amoxycillin");
        SALT_ALIASES.put("ibuprofeno", "ibuprofen");
        SALT_ALIASES.put("ibuprofene", "ibuprofen");
        SALT_ALIASES.put("azitromicina", "azithromycin");
        SALT_ALIASES.put("azithromycine", "azithromycin");
        SALT_ALIASES.put("omeprazol", "omeprazole");
        SALT_ALIASES.put("pantoprazol", "pantoprazole");
        SALT_ALIASES.put("metformina", "metformin");
        SALT_ALIASES.put("metformine", "metformin");
        SALT_ALIASES.put("parasetamol", "paracetamol");
        SALT_ALIASES.put("paratsetamol", "paracetamol");
    }

    /**
     * Converts spoken strength/number phrases into digits so voice/type queries like
     * "dolo six fifty", "pan forty", "augmentin six twenty five", "ecosprin seventy five"
     * match Indian brand strengths cleanly.
     */
    public static String convertSpokenNumbers(String s) {
        if (s == null || s.isEmpty()) return "";
        String out = s;
        // Multi-word strength numbers first
        out = out.replaceAll("\\bsix\\s+twenty\\s+five\\b", "625")
                 .replaceAll("\\bsix\\s+fifty\\b", "650")
                 .replaceAll("\\bfive\\s+hundred\\b", "500")
                 .replaceAll("\\bfour\\s+hundred\\b", "400")
                 .replaceAll("\\bthree\\s+hundred\\b", "300")
                 .replaceAll("\\btwo\\s+fifty\\b", "250")
                 .replaceAll("\\btwo\\s+hundred\\b", "200")
                 .replaceAll("\\bone\\s+fifty\\b", "150")
                 .replaceAll("\\bone\\s+twenty\\b", "120")
                 .replaceAll("\\bone\\s+hundred\\b", "100")
                 .replaceAll("\\bseventy\\s+five\\b", "75")
                 .replaceAll("\\btwenty\\s+five\\b", "25")
                 .replaceAll("\\bthirty\\s+five\\b", "35")
                 .replaceAll("\\bforty\\s+five\\b", "45")
                 .replaceAll("\\bsixty\\s+five\\b", "65")
                 .replaceAll("\\bninety\\b", "90")
                 .replaceAll("\\beighty\\b", "80")
                 .replaceAll("\\bseventy\\b", "70")
                 .replaceAll("\\bsixty\\b", "60")
                 .replaceAll("\\bfifty\\b", "50")
                 .replaceAll("\\bforty\\b", "40")
                 .replaceAll("\\bthirty\\b", "30")
                 .replaceAll("\\btwenty\\b", "20")
                 .replaceAll("\\bten\\b", "10")
                 .replaceAll("\\bfive\\b", "5");
        return out.replaceAll("\\s+", " ").trim();
    }

    /**
     * Shared query normalizer for BOTH Type-and-Search and Voice Search:
     * strips accents, fixes split symptom words, converts spoken strength numbers,
     * and maps international/British salt spellings without collapsing English illness keywords.
     */
    public static String normalizeSearchQuery(String raw) {
        if (raw == null) return "";
        String nfkd = Normalizer.normalize(raw, Normalizer.Form.NFKD);
        StringBuilder sb = new StringBuilder(nfkd.length());
        for (int i = 0; i < nfkd.length(); i++) {
            char ch = nfkd.charAt(i);
            if (ch <= 127) sb.append(ch);
        }
        String cleaned = sb.toString().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9.+\\-\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        cleaned = cleaned
                .replace("head ache", "headache")
                .replace("stomach ache", "stomachache")
                .replace("tooth ache", "toothache")
                .replace("back ache", "backache")
                .replace("heart burn", "heartburn")
                .replace("ring worm", "ringworm");
        cleaned = convertSpokenNumbers(cleaned);
        if (cleaned.isEmpty()) return "";
        String[] parts = cleaned.split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            String mappedPart = SALT_ALIASES.getOrDefault(part, part);
            if (out.length() > 0) out.append(' ');
            out.append(mappedPart);
        }
        return out.toString();
    }

    /**
     * Checks if speech recognition service is available on this device.
     */
    public static boolean isVoiceRecognitionAvailable(Context context) {
        if (context == null) return false;
        try {
            PackageManager pm = context.getPackageManager();
            Intent test = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            List<ResolveInfo> list = pm.queryIntentActivities(test, 0);
            return list != null && !list.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Records a medicine lookup/view so frequently used medicines rank higher in voice biasing.
     */
    public static void recordUsage(Context context, String medName) {
        if (context == null || medName == null) return;
        String clean = medName.trim();
        if (clean.length() < 3) return;
        if (clean.length() > 48) clean = clean.substring(0, 48).trim();
        try {
            SharedPreferences sp = context.getApplicationContext()
                    .getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE);
            Map<String, ?> all = sp.getAll();
            int cur = 0;
            Object existing = all.get(clean);
            if (existing instanceof Integer) cur = (Integer) existing;
            SharedPreferences.Editor ed = sp.edit();
            if (all.size() >= MAX_STORED_USAGE_ENTRIES && !all.containsKey(clean)) {
                // Prune single-use entries to keep preferences compact
                for (Map.Entry<String, ?> e : all.entrySet()) {
                    if (e.getValue() instanceof Integer && ((Integer) e.getValue()) <= 1) {
                        ed.remove(e.getKey());
                    }
                }
            }
            ed.putInt(clean, cur + 1).apply();
        } catch (Throwable ignored) { }
    }

    /**
     * Returns up to {@code limit} top medicine names combining Day-1 seeded Indian market leaders
     * with dynamic clinic/user usage counts.
     */
    public static ArrayList<String> getTopBiasingWords(Context context, int limit) {
        int cap = Math.max(1, Math.min(limit, MAX_BIASING_WORDS));
        Map<String, Integer> scores = new HashMap<>(SEEDED_INDIAN_MEDS.size() * 2);
        for (String s : SEEDED_INDIAN_MEDS) {
            scores.put(s, SEEDED_BASE_WEIGHT);
        }
        if (context != null) {
            try {
                SharedPreferences sp = context.getApplicationContext()
                        .getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE);
                for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                    if (e.getValue() instanceof Integer) {
                        String key = e.getKey();
                        int val = (Integer) e.getValue();
                        Integer base = scores.get(key);
                        scores.put(key, (base == null ? 0 : base) + val);
                    }
                }
            } catch (Throwable ignored) { }
        }
        List<Map.Entry<String, Integer>> ranked = new ArrayList<>(scores.entrySet());
        ranked.sort((a, b) -> {
            int cmp = Integer.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareToIgnoreCase(b.getKey());
        });
        ArrayList<String> out = new ArrayList<>(Math.min(cap, ranked.size()));
        for (int i = 0; i < ranked.size() && out.size() < cap; i++) {
            out.add(ranked.get(i).getKey());
        }
        return out;
    }

    /**
     * Builds standard English voice search intent with Indian medicine biasing (API 33+).
     */
    public static Intent buildEnglishVoiceIntent(Context context, String prompt) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, DEFAULT_LOCALE);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, DEFAULT_LOCALE);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 800L);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                prompt == null ? "Ask about a medicine" : prompt);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ArrayList<String> biasing = getTopBiasingWords(context, MAX_BIASING_WORDS);
            if (!biasing.isEmpty()) {
                intent.putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, biasing);
            }
        }
        return intent;
    }

    /**
     * Builds standard English voice search intent.
     */
    public static Intent buildEnglishVoiceIntent(String prompt) {
        return buildEnglishVoiceIntent(null, prompt);
    }

    /**
     * Normalizes all spoken candidates into unique, clean English database search tokens,
     * preserving priority order (synonym matches first, then remaining cleaned hypotheses).
     */
    public static List<String> normalizeSpokenCandidatesForDb(List<String> candidates) {
        if (candidates == null || candidates.isEmpty()) return Collections.emptyList();
        Set<String> ordered = new LinkedHashSet<>();
        for (String c : candidates) {
            if (c != null && !c.trim().isEmpty()) {
                String mapped = mapAndClean(c);
                if (!mapped.isEmpty() && ENGLISH_SYNONYM_MAP.containsKey(mapped)) {
                    ordered.add(mapped);
                }
            }
        }
        for (String c : candidates) {
            if (c != null && !c.trim().isEmpty()) {
                String mapped = mapAndClean(c);
                if (!mapped.isEmpty()) ordered.add(mapped);
            }
        }
        return new ArrayList<>(ordered);
    }

    /**
     * Normalizes spoken candidates into clean English database search tokens.
     */
    public static String normalizeSpokenQueryForDb(List<String> candidates) {
        if (candidates == null || candidates.isEmpty()) return "";

        for (String c : candidates) {
            if (c != null && !c.trim().isEmpty()) {
                String mapped = mapAndClean(c);
                if (!mapped.isEmpty() && ENGLISH_SYNONYM_MAP.containsKey(mapped)) {
                    return mapped;
                }
            }
        }

        // Return first cleaned candidate
        for (String c : candidates) {
            if (c != null && !c.trim().isEmpty()) {
                String mapped = mapAndClean(c);
                if (!mapped.isEmpty()) return mapped;
            }
        }
        return "";
    }

    public static String normalizeSpokenQueryForDb(String spoken) {
        if (spoken == null || spoken.trim().isEmpty()) return "";
        return mapAndClean(spoken);
    }

    public static String mapAndClean(String raw) {
        if (raw == null) return "";
        // Strip accents (e.g. paracétamol -> paracetamol)
        String nfkd = Normalizer.normalize(raw, Normalizer.Form.NFKD);
        StringBuilder sb = new StringBuilder(nfkd.length());
        for (int i = 0; i < nfkd.length(); i++) {
            char ch = nfkd.charAt(i);
            if (ch <= 127) sb.append(ch);
        }

        String cleaned = sb.toString().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9.+\\-\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Remove common spoken English filler phrases & fix speech-to-text word splits
        cleaned = cleaned
                .replace("head ache", "headache")
                .replace("stomach ache", "stomachache")
                .replace("tooth ache", "toothache")
                .replace("back ache", "backache")
                .replace("heart burn", "heartburn")
                .replace("ring worm", "ringworm")
                .replaceAll(
                "\\b(tell me about|what is the price of|price of|tablet price|capsule price|medicine price|ki dawa|ka price)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();

        cleaned = convertSpokenNumbers(cleaned);
        if (cleaned.isEmpty()) return "";

        // Exact phrase match in synonym dictionary
        String exact = ENGLISH_SYNONYM_MAP.get(cleaned);
        if (exact != null) return exact;

        // Token-by-token replacement (e.g. "acetaminophen 650" -> "paracetamol 650")
        String[] parts = cleaned.split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            String mappedPart = ENGLISH_SYNONYM_MAP.getOrDefault(part, part);
            if (out.length() > 0) out.append(' ');
            out.append(mappedPart);
        }
        return out.toString();
    }

    /**
     * Sets TextToSpeech output to English (en-IN default, fallback UK/US).
     */
    public static void applyEnglishSpeechLocale(TextToSpeech tts) {
        if (tts == null) return;
        try {
            Locale target = new Locale("en", "IN");
            int r = tts.isLanguageAvailable(target);
            if (r >= TextToSpeech.LANG_AVAILABLE) {
                tts.setLanguage(target);
            } else {
                r = tts.setLanguage(Locale.UK);
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.US);
                }
            }
            tts.setSpeechRate(0.84f);
        } catch (Throwable ignored) {}
    }

    /**
     * Sanitizes medicine card text for natural English TTS pronunciation.
     */
    public static String formatCardTextForEnglishSpeech(String rawCardSummary) {
        if (rawCardSummary == null) return "";
        return rawCardSummary
                .replace("₹", "Rupees ")
                .replaceAll("(?i)\\bmg\\b", "milligrams")
                .replaceAll("(?i)\\bmcg\\b", "micrograms")
                .replaceAll("(?i)\\bml\\b", "milliliters");
    }
}
