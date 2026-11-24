package com.drgenz;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.icu.text.Transliterator;
import android.os.Build;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Multilingual Voice Assistant & TTS speech helper for Indian Medical Database.
 * Recognizes 10 major Indian languages + 8 major foreign languages via Google Speech Recognition,
 * maps spoken symptoms and foreign drug salt variations into canonical English/Latin database terms,
 * and configures TextToSpeech output in clear English pronunciation.
 * All UI labels, buttons, and displays remain 100% in English.
 */
public final class MultilingualVoiceHelper {

    public static final String DEFAULT_TAG = "en-IN";
    public static final String PREFS_NAME = "drgenz_voice_prefs";
    public static final String KEY_VOICE_LANG_INDEX = "voice_lang_idx";

    public static final class LanguageOption {
        public final String label;
        public final String bcp47Tag;

        public LanguageOption(String label, String bcp47Tag) {
            this.label = label;
            this.bcp47Tag = bcp47Tag;
        }

        @Override
        public String toString() {
            return label; // Allows direct display in ArrayAdapter<LanguageOption> for Spinner
        }
    }

    // Supported 19 Languages: English (India) default + 10 Major Indian + 8 Major Foreign
    // Labels are strictly in English to keep all app UI uniform and clean
    public static final LanguageOption[] SUPPORTED_LANGUAGES = {
        // Default (Index 0)
        new LanguageOption("Voice: English (India)", "en-IN"),

        // Major Indian Languages (English UI labels only)
        new LanguageOption("Voice: Hindi", "hi-IN"),
        new LanguageOption("Voice: Marathi", "mr-IN"),
        new LanguageOption("Voice: Tamil", "ta-IN"),
        new LanguageOption("Voice: Telugu", "te-IN"),
        new LanguageOption("Voice: Bengali", "bn-IN"),
        new LanguageOption("Voice: Gujarati", "gu-IN"),
        new LanguageOption("Voice: Kannada", "kn-IN"),
        new LanguageOption("Voice: Malayalam", "ml-IN"),
        new LanguageOption("Voice: Punjabi", "pa-IN"),
        new LanguageOption("Voice: Urdu", "ur-IN"),

        // Major Foreign Languages (English UI labels only)
        new LanguageOption("Voice: English (US)", "en-US"),
        new LanguageOption("Voice: English (UK)", "en-GB"),
        new LanguageOption("Voice: Arabic", "ar-SA"),
        new LanguageOption("Voice: French", "fr-FR"),
        new LanguageOption("Voice: Spanish", "es-ES"),
        new LanguageOption("Voice: German", "de-DE"),
        new LanguageOption("Voice: Russian", "ru-RU"),
        new LanguageOption("Voice: Portuguese", "pt-PT")
    };

    // Maps spoken symptoms & US/EU salt spellings -> Indian DB canonical terms
    private static final Map<String, String> MULTILINGUAL_TO_DB_MAP = new HashMap<>(160);

    static {
        // 1. US / European Drug Salt Spelling Variations -> Indian Pharmacopoeia (IP)
        MULTILINGUAL_TO_DB_MAP.put("acetaminophen", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("tylenol", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("albuterol", "salbutamol");
        MULTILINGUAL_TO_DB_MAP.put("amoxicillin", "amoxycillin");     // Indian TSVs use 'y'
        MULTILINGUAL_TO_DB_MAP.put("amoxicilina", "amoxycillin");     // ES / PT
        MULTILINGUAL_TO_DB_MAP.put("amoxicilline", "amoxycillin");    // FR
        MULTILINGUAL_TO_DB_MAP.put("ibuprofeno", "ibuprofen");        // ES / PT
        MULTILINGUAL_TO_DB_MAP.put("ibuprofene", "ibuprofen");        // FR / IT
        MULTILINGUAL_TO_DB_MAP.put("azitromicina", "azithromycin");   // ES / PT / IT
        MULTILINGUAL_TO_DB_MAP.put("azithromycine", "azithromycin");  // FR
        MULTILINGUAL_TO_DB_MAP.put("omeprazol", "omeprazole");        // ES / DE
        MULTILINGUAL_TO_DB_MAP.put("pantoprazol", "pantoprazole");    // ES / DE
        MULTILINGUAL_TO_DB_MAP.put("metformina", "metformin");        // ES / PT / IT
        MULTILINGUAL_TO_DB_MAP.put("metformine", "metformin");        // FR
        MULTILINGUAL_TO_DB_MAP.put("parasetamol", "paracetamol");     // RU / AR transliterated
        MULTILINGUAL_TO_DB_MAP.put("paratsetamol", "paracetamol");    // RU transliterated
        MULTILINGUAL_TO_DB_MAP.put("barasitamul", "paracetamol");     // AR transliterated
        MULTILINGUAL_TO_DB_MAP.put("pairasitamol", "paracetamol");    // HI transliterated
        MULTILINGUAL_TO_DB_MAP.put("parasitamol", "paracetamol");     // HI transliterated

        // 2. Major Indian Spoken Symptoms (Transliterated & Romanized)
        MULTILINGUAL_TO_DB_MAP.put("bukhar", "paracetamol");          // HI / UR / PA (fever)
        MULTILINGUAL_TO_DB_MAP.put("taap", "paracetamol");            // MR / GU (fever)
        MULTILINGUAL_TO_DB_MAP.put("jwaram", "paracetamol");          // TE / ML / KN (fever)
        MULTILINGUAL_TO_DB_MAP.put("kaychal", "paracetamol");         // TA (fever)
        MULTILINGUAL_TO_DB_MAP.put("kaycal", "paracetamol");          // TA fallback
        MULTILINGUAL_TO_DB_MAP.put("jor", "paracetamol");             // BN (fever)
        MULTILINGUAL_TO_DB_MAP.put("sar dard", "paracetamol");        // headache
        MULTILINGUAL_TO_DB_MAP.put("sir dard", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("sardard", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("sirdard", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("headache", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("acidity", "pantoprazole");
        MULTILINGUAL_TO_DB_MAP.put("gas", "pantoprazole");
        MULTILINGUAL_TO_DB_MAP.put("khansi", "cough");
        MULTILINGUAL_TO_DB_MAP.put("khokla", "cough");
        MULTILINGUAL_TO_DB_MAP.put("sardi", "cetirizine");
        MULTILINGUAL_TO_DB_MAP.put("sugar", "metformin");
        MULTILINGUAL_TO_DB_MAP.put("bp", "telmisartan");
        MULTILINGUAL_TO_DB_MAP.put("pet dard", "dicyclomine");
        MULTILINGUAL_TO_DB_MAP.put("ulti", "ondansetron");
        MULTILINGUAL_TO_DB_MAP.put("dast", "loperamide");

        // 3. Major Foreign Spoken Symptoms (ES, FR, DE, AR, RU, PT)
        MULTILINGUAL_TO_DB_MAP.put("fiebre", "paracetamol");          // Spanish (fever)
        MULTILINGUAL_TO_DB_MAP.put("dolor de cabeza", "paracetamol"); // Spanish (headache)
        MULTILINGUAL_TO_DB_MAP.put("fievre", "paracetamol");          // French (fever)
        MULTILINGUAL_TO_DB_MAP.put("mal de tete", "paracetamol");     // French (headache)
        MULTILINGUAL_TO_DB_MAP.put("fieber", "paracetamol");          // German (fever)
        MULTILINGUAL_TO_DB_MAP.put("kopfschmerzen", "paracetamol");   // German (headache)
        MULTILINGUAL_TO_DB_MAP.put("febre", "paracetamol");           // Portuguese (fever)
        MULTILINGUAL_TO_DB_MAP.put("dor de cabeca", "paracetamol");   // Portuguese (headache)
        MULTILINGUAL_TO_DB_MAP.put("humma", "paracetamol");           // Arabic translit (fever)
        MULTILINGUAL_TO_DB_MAP.put("al humma", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("al-humma", "paracetamol");
        MULTILINGUAL_TO_DB_MAP.put("suda", "paracetamol");            // Arabic translit (headache)
        MULTILINGUAL_TO_DB_MAP.put("temperatura", "paracetamol");     // Russian translit (fever)
        MULTILINGUAL_TO_DB_MAP.put("grippe", "paracetamol");          // Flu / cold (FR/DE)
        MULTILINGUAL_TO_DB_MAP.put("gripe", "paracetamol");           // Flu / cold (ES/PT)
    }

    private MultilingualVoiceHelper() {}

    /**
     * Checks if Google Speech Recognition or an equivalent voice recognition service
     * is available on this device (e.g. safeguards against non-GMS / Fire OS tablets).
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
     * Builds a voice recognition intent targeting the selected language BCP-47 tag.
     * Includes language auto-switching hints on Android 14+ (API 34-36).
     */
    public static Intent buildVoiceSearchIntent(Context context, String bcp47Tag) {
        String activeTag = (bcp47Tag == null || bcp47Tag.trim().isEmpty()) ? DEFAULT_TAG : bcp47Tag.trim();

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeTag);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeTag);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak medicine or salt (" + activeTag + ")");

        // Android 14+ (API 34-36): Auto-detects switching between Indian/Foreign + English
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,
                    RecognizerIntent.LANGUAGE_SWITCH_BALANCED);
            ArrayList<String> switchPool = new ArrayList<>();
            switchPool.add(activeTag);
            if (!"en-IN".equals(activeTag)) switchPool.add("en-IN");
            if (!"en-US".equals(activeTag)) switchPool.add("en-US");
            if (!"hi-IN".equals(activeTag)) switchPool.add("hi-IN");
            intent.putStringArrayListExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES, switchPool);
        }

        return intent;
    }

    /**
     * Normalizes spoken input from ANY Indian or Foreign language into clean
     * ASCII English search tokens matching prices_<letter>.tsv and .dgm shards.
     */
    public static String normalizeSpokenQueryForDb(List<String> candidates) {
        if (candidates == null || candidates.isEmpty()) return "";

        String primary = candidates.get(0);
        if (primary != null && !primary.trim().isEmpty()) {
            if (isPureAscii(primary)) {
                String mapped = mapAndClean(primary);
                if (!mapped.isEmpty()) return mapped;
            }
            // Transliterate primary if it has non-ASCII characters
            String latin = toAsciiLatin(primary);
            String mapped = mapAndClean(latin);
            if (!mapped.isEmpty() && (!mapped.equals(latin.trim()) || MULTILINGUAL_TO_DB_MAP.containsKey(mapped))) {
                return mapped;
            }
        }

        // Check subsequent candidates in priority order if they give a direct match
        for (int i = 1; i < candidates.size(); i++) {
            String c = candidates.get(i);
            if (c == null) continue;
            if (isPureAscii(c)) {
                String mapped = mapAndClean(c);
                if (MULTILINGUAL_TO_DB_MAP.containsKey(mapped)) return mapped;
            }
        }

        // Fallback: transliterate and clean primary
        if (primary != null) {
            String latin = toAsciiLatin(primary);
            return mapAndClean(latin);
        }

        return "";
    }

    public static String normalizeSpokenQueryForDb(String spoken) {
        if (spoken == null || spoken.trim().isEmpty()) return "";
        List<String> list = new ArrayList<>(1);
        list.add(spoken);
        return normalizeSpokenQueryForDb(list);
    }

    public static boolean isPureAscii(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 127) return false;
        }
        return true;
    }

    public static String toAsciiLatin(String text) {
        if (text == null) return "";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                Transliterator tr = Transliterator.getInstance("Any-Latin; Latin-ASCII");
                if (tr != null) {
                    return tr.transliterate(text);
                }
            } catch (Throwable ignored) {}
        }
        // Fallback for Android 8.0 - 9.0 and host JVM unit tests
        // (strips accents like é, ñ, ü & converts Indic/Arabic digits)
        try {
            String nfkd = Normalizer.normalize(text, Normalizer.Form.NFKD);
            StringBuilder sb = new StringBuilder(nfkd.length());
            for (int i = 0; i < nfkd.length(); i++) {
                char ch = nfkd.charAt(i);
                if (Character.isDigit(ch)) {
                    sb.append(Character.getNumericValue(ch));
                } else if (ch <= 127) {
                    sb.append(ch);
                }
            }
            return sb.toString();
        } catch (Throwable t) {
            return text;
        }
    }

    public static String mapAndClean(String rawLatin) {
        if (rawLatin == null) return "";
        String cleaned = rawLatin.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9.+\\-\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Remove common spoken filler phrases across EN / HI / ES / FR / DE
        cleaned = cleaned.replaceAll(
                "\\b(ka price|ki dawa|tablet price|precio de|prix de|preis fur|tell me about|price of)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (cleaned.isEmpty()) return "";

        // Exact phrase match in multilingual dictionary
        String exact = MULTILINGUAL_TO_DB_MAP.get(cleaned);
        if (exact != null) return exact;

        // Token-by-token replacement (e.g., "acetaminophen 650" -> "paracetamol 650")
        String[] parts = cleaned.split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            String mappedPart = MULTILINGUAL_TO_DB_MAP.getOrDefault(part, part);
            if (out.length() > 0) out.append(' ');
            out.append(mappedPart);
        }
        return out.toString();
    }

    /**
     * Sets TextToSpeech (`🔊 Speak`) to Indian English by default, or matches US/UK
     * accent if user selected an English foreign locale that reads English drug cards cleanly.
     */
    public static void applySpeechOutputLocale(TextToSpeech tts, String selectedBcp47Tag) {
        if (tts == null) return;
        try {
            String ttsTag = ("en-US".equals(selectedBcp47Tag) || "en-GB".equals(selectedBcp47Tag))
                    ? selectedBcp47Tag
                    : DEFAULT_TAG;

            Locale target = Locale.forLanguageTag(ttsTag);
            if (tts.isLanguageAvailable(target) >= TextToSpeech.LANG_AVAILABLE) {
                tts.setLanguage(target);
            } else {
                tts.setLanguage(Locale.UK);
            }
            tts.setSpeechRate(0.95f);
        } catch (Throwable ignored) {}
    }

    /**
     * Sanitizes raw medicine card summaries and prices so they are pronounced
     * naturally and clinically accurate in English by Android's TTS engine.
     */
    public static String formatCardTextForEnglishSpeech(String rawCardSummary) {
        if (rawCardSummary == null) return "";
        return rawCardSummary
                .replace("₹", "Rupees ")
                .replaceAll("(?i)\\bmg\\b", "milligrams")
                .replaceAll("(?i)\\bmcg\\b", "micrograms")
                .replaceAll("(?i)\\bml\\b", "milliliters");
    }

    // --- SharedPreferences Helpers ---

    public static int getSavedLanguageIndex(Context context) {
        if (context == null) return 0;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            int idx = prefs.getInt(KEY_VOICE_LANG_INDEX, 0);
            if (idx < 0 || idx >= SUPPORTED_LANGUAGES.length) return 0;
            return idx;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void saveLanguageIndex(Context context, int index) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putInt(KEY_VOICE_LANG_INDEX, index).apply();
        } catch (Throwable ignored) {}
    }

    public static String getActiveLanguageTag(Context context) {
        int idx = getSavedLanguageIndex(context);
        return SUPPORTED_LANGUAGES[idx].bcp47Tag;
    }
}
