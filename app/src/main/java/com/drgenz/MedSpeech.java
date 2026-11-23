package com.drgenz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns an Indian medicine record into sentences that sound natural when read by a text-to-speech engine
 * ("It is used for ..., and ...") instead of reading labels and symbols aloud.
 */
public final class MedSpeech {
    private MedSpeech() { }

    private static String nz(String s) { return s == null ? "" : s.trim(); }

    private static boolean isNA(String s) {
        String t = nz(s);
        return t.isEmpty() || t.equalsIgnoreCase("NA") || t.equalsIgnoreCase("N/A") || t.equals("-");
    }

    private static final Pattern MG = Pattern.compile("(\\d)\\s?mg\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MCG = Pattern.compile("(\\d)\\s?(?:mcg|µg|ug)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern GM = Pattern.compile("(\\d)\\s?(?:gm|g)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ML = Pattern.compile("(\\d)\\s?ml\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern IU = Pattern.compile("(\\d)\\s?iu\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PCT = Pattern.compile("(\\d)\\s?%");
    private static final Pattern WORD_ML = Pattern.compile("\\bml\\b", Pattern.CASE_INSENSITIVE);

    /** Expands units and symbols so "paracetamol 500mg/650mg tablet" is read clearly. */
    static String speakable(String s) {
        if (s == null) return "";
        String t = s.trim();
        t = MCG.matcher(t).replaceAll("$1 micrograms");
        t = MG.matcher(t).replaceAll("$1 milligrams");
        t = GM.matcher(t).replaceAll("$1 grams");
        t = ML.matcher(t).replaceAll("$1 millilitres");
        t = IU.matcher(t).replaceAll("$1 international units");
        t = PCT.matcher(t).replaceAll("$1 percent");
        t = WORD_ML.matcher(t).replaceAll("millilitres");
        t = t.replace("&", " and ").replace("+", " plus ").replace("/", " and ")
                .replace("(", ", ").replace(")", ", ").replace("*", " ").replace("_", " ").replace(";", ", ");
        t = t.replaceAll("\\s+", " ").replaceAll("\\s+,", ",").replaceAll(",\\s*,", ",").replaceAll("^[,\\s]+|[,\\s]+$", "");
        return t;
    }

    private static String calm(String s) {
        String t = nz(s);
        if (t.length() > 4 && t.equals(t.toUpperCase(Locale.ROOT)) && !t.equals(t.toLowerCase(Locale.ROOT))) t = t.toLowerCase(Locale.ROOT);
        return t;
    }

    static String list(List<String> items) {
        int n = items.size();
        if (n == 0) return "";
        if (n == 1) return items.get(0);
        if (n == 2) return items.get(0) + " and " + items.get(1);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) { if (i > 0) b.append(i == n - 1 ? ", and " : ", "); b.append(items.get(i)); }
        return b.toString();
    }

    private static List<String> gather(Map<String, String> m, String prefix, int count, boolean lowerFirst) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String v = nz(m.get(prefix + i));
            if (v.isEmpty()) continue;
            v = speakable(v);
            if (lowerFirst && v.length() > 1 && Character.isUpperCase(v.charAt(0)) && Character.isLowerCase(v.charAt(1))) v = Character.toLowerCase(v.charAt(0)) + v.substring(1);
            if (!v.isEmpty() && !out.contains(v)) out.add(v);
        }
        return out;
    }

    private static String sentence(String s) {
        String t = s.trim();
        if (t.isEmpty()) return "";
        char last = t.charAt(t.length() - 1);
        return (last == '.' || last == '!' || last == '?') ? t + " " : t + ". ";
    }

    /** Indian database record */
    public static String indian(Map<String, String> m, String disclaimer) {
        StringBuilder s = new StringBuilder();
        s.append(sentence(speakable(nz(m.get("name")))));
        String ther = calm(m.get("Therapeutic Class"));
        if (!isNA(ther)) s.append(sentence("It belongs to the " + speakable(ther) + " therapeutic class"));
        String action = nz(m.get("Action Class"));
        if (!isNA(action)) s.append(sentence("Its action class is " + speakable(MedCondition.groupLabel(action))));
        String chem = nz(m.get("Chemical Class"));
        if (!isNA(chem)) s.append(sentence("Its chemical class is " + speakable(chem)));
        List<String> uses = gather(m, "use", 5, true);
        if (!uses.isEmpty()) s.append(sentence("It is used for " + list(uses)));
        List<String> side = gather(m, "sideEffect", 42, true);
        if (!side.isEmpty()) s.append(sentence("Common side effects include " + list(side)));
        else s.append("No side effects are listed for this medicine in the database. ");
        List<String> subs = gather(m, "substitute", 5, false);
        if (!subs.isEmpty()) s.append(sentence("Listed substitutes are " + list(subs)));
        String habit = nz(m.get("Habit Forming"));
        if (habit.equalsIgnoreCase("yes")) s.append("This medicine is habit forming. ");
        else if (habit.equalsIgnoreCase("no")) s.append("This medicine is not habit forming. ");
        s.append("Confirm current prescribing information before clinical use. ");
        s.append(sentence(disclaimer));
        return s.toString().trim();
    }
}
