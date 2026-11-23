package com.drgenz;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Spelling tolerance for ingredient searches: Indian labels say "amoxycillin" and "cefalexin" where a person types
 * "amoxicillin" and "cephalexin". Pure Java (unit-tested).
 */
public final class Spelling {
    private Spelling() { }

    private static final Set<String> FORM_WORDS = new HashSet<>(Arrays.asList("tablet", "tablets", "capsule", "capsules", "syrup", "injection",
            "cream", "ointment", "solution", "suspension", "powder", "sachet", "lotion", "drops", "spray", "caplet", "gel"));

    /**
     * The query with every word that is not a known ingredient replaced by the closest known ingredient (at most 2 letters different;
     * the more common one wins a tie), or null when no word would change. {@code vocabulary} maps an ingredient word to how often it occurs.
     */
    public static String alternative(String query, Map<String, Integer> vocabulary) {
        if (query == null || vocabulary == null || vocabulary.isEmpty()) return null;
        String[] words = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        boolean changed = false;
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.length() < 6 || !w.matches("[a-z\\-]+") || FORM_WORDS.contains(w) || vocabulary.containsKey(w)) continue;
            String best = null; int bestD = 3, bestFreq = -1;
            for (Map.Entry<String, Integer> e : vocabulary.entrySet()) {
                String v = e.getKey();
                if (v.charAt(0) != w.charAt(0) || Math.abs(v.length() - w.length()) > 2) continue;
                int d = distance(w, v, 2);
                if (d < bestD || (d == bestD && e.getValue() > bestFreq)) { best = v; bestD = d; bestFreq = e.getValue(); }
            }
            if (best != null) { words[i] = best; changed = true; }
        }
        return changed ? String.join(" ", words) : null;
    }

    /** Number of single-letter changes (add, remove, replace) between two words; returns max + 1 when it is more than {@code max}. */
    static int distance(String a, String b, int max) {
        int n = a.length(), m = b.length();
        if (Math.abs(n - m) > max) return max + 1;
        int[] prev = new int[m + 1], cur = new int[m + 1];
        for (int j = 0; j <= m; j++) prev[j] = j;
        for (int i = 1; i <= n; i++) {
            cur[0] = i;
            int rowMin = cur[0];
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
                rowMin = Math.min(rowMin, cur[j]);
            }
            if (rowMin > max) return max + 1;
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[m] > max ? max + 1 : prev[m];
    }
}
