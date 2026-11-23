package com.drgenz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Search, sorting, per-tablet price, "cheaper with the same ingredients" and the texts (card and spoken) of the
 * Indian Medicine Prices module. Pure Java (no Android classes) so it can be unit-tested.
 */
public final class PriceLogic {
    private PriceLogic() { }

    public static final String PRICE_DISCLAIMER = "Indian Medicine Prices for reference only.";

    public static final int SORT_BEST = 0, SORT_LOW = 1, SORT_HIGH = 2, SORT_NAME = 3;

    // ---------------------------------------------------------------- text helpers
    static String norm(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT);
        int n = t.length();
        boolean clean = n > 0 && t.charAt(0) > ' ' && t.charAt(0) != '\u00a0' && t.charAt(n - 1) > ' ' && t.charAt(n - 1) != '\u00a0';
        for (int i = 0; clean && i < n; i++) {
            char c = t.charAt(i);
            if (c == '\u00a0' || (c < ' ') || (c == ' ' && i + 1 < n && t.charAt(i + 1) == ' ')) clean = false;
        }
        if (clean) return t;                                  // the usual case: nothing to collapse
        StringBuilder b = new StringBuilder(n);
        boolean space = false;
        for (int i = 0; i < n; i++) {
            char c = t.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r' || c == '\u00a0') space = true;
            else { if (space && b.length() > 0) b.append(' '); space = false; b.append(c); }
        }
        return b.toString().trim();
    }

    static List<String> tokens(String q) {
        List<String> t = new ArrayList<>();
        for (String w : norm(q).split(" ")) if (!w.isEmpty()) t.add(w);
        return t;
    }

    /** Which file holds names starting like this query: a..z, or "_" for digits and symbols. */
    public static String shardFor(String q) {
        String n = norm(q);
        if (n.isEmpty()) return "_";
        char c = n.charAt(0);
        return (c >= 'a' && c <= 'z') ? String.valueOf(c) : "_";
    }

    // ---------------------------------------------------------------- forms
    static final String[] FORM_KEYS = {"tablet", "syrup", "capsule", "injection", "drops", "cream", "ointment", "gel", "lotion", "spray", "powder", "solution"};
    private static final Map<String, String[]> FORM_NEEDLES = new HashMap<>();
    static {
        FORM_NEEDLES.put("syrup", new String[]{"syrup", "suspension", "tonic", "elixir", "oral solution", "oral liquid"});
        FORM_NEEDLES.put("tablet", new String[]{"tablet"});
        FORM_NEEDLES.put("tabcap", new String[]{"tablet", "capsule", "caplet"});      // the "Tablet / Capsule" choice
        FORM_NEEDLES.put("capsule", new String[]{"capsule"});
        FORM_NEEDLES.put("injection", new String[]{"injection"});
        FORM_NEEDLES.put("drops", new String[]{"drops", "drop"});
        FORM_NEEDLES.put("cream", new String[]{"cream"});
        FORM_NEEDLES.put("ointment", new String[]{"ointment"});
        FORM_NEEDLES.put("gel", new String[]{"gel"});
        FORM_NEEDLES.put("lotion", new String[]{"lotion"});
        FORM_NEEDLES.put("spray", new String[]{"spray"});
        FORM_NEEDLES.put("powder", new String[]{"powder", "sachet"});
        FORM_NEEDLES.put("solution", new String[]{"solution"});
    }

    /** True when form is empty (no filter) or the product name says it is that form. */
    static boolean formMatches(PriceItem it, String form) {
        if (form == null || form.isEmpty()) return true;
        String[] needles = FORM_NEEDLES.get(form);
        if (needles == null) return true;
        for (String n : needles) if (it.key.contains(n)) return true;
        return false;
    }

    /** The form the product name states ("tablet", "syrup" ...), or "" when it states none. */
    static String formOf(PriceItem it) {
        for (String f : FORM_KEYS) if (formMatches(it, f)) return f;
        return "";
    }

    // ---------------------------------------------------------------- search
    /** Does the item match every word of the query (in its name, or also in its ingredients when alsoComp)? */
    static boolean matches(PriceItem it, List<String> toks, boolean alsoComp) {
        if (toks.isEmpty()) return false;
        String hay = alsoComp ? it.key + " " + it.compKey : it.key;
        for (String t : toks) if (!hay.contains(t)) return false;
        return true;
    }

    static int rank(PriceItem it, String qn) {
        if (it.key.startsWith(qn)) return 0;
        if (it.key.contains(" " + qn)) return 1;
        if (it.key.contains(qn)) return 2;
        return 3;                                   // words found separately, or only in the ingredients
    }

    /** Collects matches of one query across any number of shards; call offer() per item, then results(). */
    public static final class Collector {
        private final String qn; private final List<String> toks; private final String form; private final double maxPrice;
        private final boolean alsoComp; private final int cap;
        private final List<PriceItem> found = new ArrayList<>();
        public Collector(String query, String form, double maxPrice, boolean alsoComp, int cap) {
            this.qn = norm(query); this.toks = tokens(query); this.form = form == null ? "" : form;
            this.maxPrice = maxPrice; this.alsoComp = alsoComp; this.cap = cap;
        }
        public void offer(PriceItem it) {
            if (found.size() >= cap) return;
            if (maxPrice > 0 && it.mrp > maxPrice) return;
            if (!formMatches(it, form)) return;
            if (matches(it, toks, alsoComp)) found.add(it);
        }
        public boolean full() { return found.size() >= cap; }
        /** Tablets and capsules first; then best match (name starts with the query, then shorter names, then cheaper). */
        public List<PriceItem> results() {
            final String q = qn;
            List<PriceItem> r = new ArrayList<>(found);
            Collections.sort(r, new Comparator<PriceItem>() {
                @Override public int compare(PriceItem a, PriceItem b) {
                    int fa = MedOrder.formRank(a.name + " " + a.pack), fb = MedOrder.formRank(b.name + " " + b.pack);
                    if (fa != fb) return fa < fb ? -1 : 1;
                    int ra = rank(a, q), rb = rank(b, q);
                    if (ra != rb) return ra < rb ? -1 : 1;
                    if (a.key.length() != b.key.length()) return a.key.length() < b.key.length() ? -1 : 1;
                    int c = Double.compare(a.mrp, b.mrp);
                    return c != 0 ? c : a.key.compareTo(b.key);
                }
            });
            return r;
        }
    }

    /** Re-orders a result list: best match (as given), price low to high, price high to low, or name. */
    public static List<PriceItem> sort(List<PriceItem> in, int mode) {
        List<PriceItem> r = new ArrayList<>(in);
        if (mode == SORT_LOW) Collections.sort(r, new Comparator<PriceItem>() { @Override public int compare(PriceItem a, PriceItem b) { int c = Double.compare(a.mrp, b.mrp); return c != 0 ? c : a.key.compareTo(b.key); } });
        else if (mode == SORT_HIGH) Collections.sort(r, new Comparator<PriceItem>() { @Override public int compare(PriceItem a, PriceItem b) { int c = Double.compare(b.mrp, a.mrp); return c != 0 ? c : a.key.compareTo(b.key); } });
        else if (mode == SORT_NAME) Collections.sort(r, new Comparator<PriceItem>() { @Override public int compare(PriceItem a, PriceItem b) { int c = a.key.compareTo(b.key); return c != 0 ? c : Double.compare(a.mrp, b.mrp); } });
        return r;
    }

    // ---------------------------------------------------------------- price per tablet / capsule
    private static final Pattern COUNT = Pattern.compile("\\bof\\s+(\\d+)\\s*(tablet|capsule)s?\\b");

    /** Number of tablets or capsules in the pack, or 0 when the pack is not a counted tablet/capsule pack. */
    static int unitsInPack(PriceItem it) {
        Matcher m = COUNT.matcher(norm(it.pack));
        if (!m.find()) return 0;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException e) { return 0; }
    }

    /** Rupees per tablet or capsule, or -1 when it cannot be worked out. */
    public static double perUnit(PriceItem it) {
        int n = unitsInPack(it);
        return n > 0 ? it.mrp / n : -1;
    }

    // ---------------------------------------------------------------- cheaper with the same ingredients
    /**
     * Finds listings with the SAME ingredients and strengths (identical composition text), the same form and a lower
     * price. Prices are compared per tablet/capsule when both packs are counted, otherwise only when the pack text is identical.
     */
    public static final class CheaperFinder {
        private final PriceItem ref; private final double refBasis; private final boolean perUnitBasis; private final String refForm;
        private final List<PriceItem> found = new ArrayList<>();
        public CheaperFinder(PriceItem ref) {
            this.ref = ref; this.refForm = formOf(ref);
            double pu = perUnit(ref);
            this.perUnitBasis = pu > 0;
            this.refBasis = perUnitBasis ? pu : ref.mrp;
        }
        public boolean possible() { return !ref.compKey.isEmpty(); }
        private double basis(PriceItem c) {
            if (perUnitBasis) { double p = perUnit(c); return p > 0 ? p : -1; }
            return c.pack.equals(ref.pack) && !ref.pack.isEmpty() ? c.mrp : -1;
        }
        public void offer(PriceItem c) {
            if (!possible() || c.sameListing(ref) || !c.compKey.equals(ref.compKey)) return;
            if (!refForm.isEmpty() && !formMatches(c, refForm)) return;
            double b = basis(c);
            if (b < 0 || b >= refBasis - 1e-9) return;
            found.add(c);
        }
        public boolean isPerUnit() { return perUnitBasis; }
        public List<PriceItem> best(int n) {
            List<PriceItem> r = new ArrayList<>(found);
            Collections.sort(r, new Comparator<PriceItem>() {
                @Override public int compare(PriceItem a, PriceItem b) {
                    int c = Double.compare(basis(a), basis(b));
                    return c != 0 ? c : a.key.compareTo(b.key);
                }
            });
            return r.size() > n ? new ArrayList<>(r.subList(0, n)) : r;
        }
    }

    // ---------------------------------------------------------------- money
    private static String indian(long whole) {
        String s = Long.toString(whole);
        if (s.length() <= 3) return s;
        String last3 = s.substring(s.length() - 3), rest = s.substring(0, s.length() - 3);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < rest.length(); i++) {
            if (i > 0 && (rest.length() - i) % 2 == 0) b.append(',');
            b.append(rest.charAt(i));
        }
        return b + "," + last3;
    }

    /** "₹125.89", "₹150", "₹10,21,992.19" (Indian digit grouping). */
    public static String rupees(double v) {
        long p = Math.round(v * 100);
        long whole = p / 100, paise = p % 100;
        return "\u20B9" + indian(whole) + (paise > 0 ? String.format(Locale.ROOT, ".%02d", paise) : "");
    }

    /** "125 rupees and 89 paise": digits only, so every speech engine reads it the same way. */
    public static String speakRupees(double v) {
        long p = Math.round(v * 100);
        long whole = p / 100, paise = p % 100;
        String w = whole + (whole == 1 ? " rupee" : " rupees");
        if (paise == 0) return w;
        if (whole == 0) return paise + " paise";
        return w + " and " + paise + " paise";
    }

    // ---------------------------------------------------------------- texts
    private static String perUnitWord(PriceItem it) {
        return norm(it.pack).contains("capsule") ? "capsule" : "tablet";
    }

    /** One short line for lists: "₹125.89 · strip of 5 tablets". */
    public static String listLine(PriceItem it) {
        String s = rupees(it.mrp);
        if (!it.pack.isEmpty()) s += " \u00B7 " + it.pack;
        double pu = perUnit(it);
        if (pu > 0) s += " (\u2248 " + rupees(Math.round(pu * 100) / 100.0) + " per " + perUnitWord(it) + ")";
        return s;
    }

    /** Text of the details card. sameCount / lo / hi describe all listings of the same name (sameCount 0 or 1 = none to mention). */
    public static String cardText(PriceItem it, int sameCount, double lo, double hi) {
        StringBuilder b = new StringBuilder();
        b.append("MRP: ").append(rupees(it.mrp)).append('\n');
        if (!it.pack.isEmpty()) {
            b.append("Pack: ").append(it.pack);
            double pu = perUnit(it);
            if (pu > 0) b.append(" (about ").append(rupees(Math.round(pu * 100) / 100.0)).append(" per ").append(perUnitWord(it)).append(')');
            b.append('\n');
        }
        if (!it.maker.isEmpty()) b.append("Manufacturer: ").append(it.maker).append('\n');
        if (!it.comp.isEmpty()) b.append("Ingredients: ").append(it.comp).append('\n');
        b.append(it.rx ? "Source page: marked \"Prescription Required\"\n" : "Source page: not marked as prescription-only\n");
        if (sameCount > 1) b.append("\nThe same name is listed ").append(sameCount).append(" times (different makers or packs), from ")
                .append(rupees(lo)).append(" to ").append(rupees(hi)).append(".\n");
        return b.toString().trim();
    }

    /** Sentences for text-to-speech (units are spoken as words by MedSpeech.speakable). */
    public static String speech(PriceItem it, int sameCount, double lo, double hi, String medDisclaimer) {
        StringBuilder b = new StringBuilder();
        b.append(MedSpeech.speakable(it.name)).append(". The listed price is ").append(speakRupees(it.mrp)).append(". ");
        if (!it.pack.isEmpty()) {
            b.append("Pack: ").append(MedSpeech.speakable(it.pack));
            double pu = perUnit(it);
            if (pu > 0) b.append(", about ").append(speakRupees(Math.round(pu * 100) / 100.0)).append(" per ").append(perUnitWord(it));
            b.append(". ");
        }
        if (!it.maker.isEmpty()) b.append("Made by ").append(MedSpeech.speakable(it.maker)).append(". ");
        if (!it.comp.isEmpty()) b.append("Ingredients: ").append(MedSpeech.speakable(it.comp)).append(". ");
        if (sameCount > 1) b.append("The same name is listed ").append(sameCount).append(" times, from ").append(speakRupees(lo)).append(" to ").append(speakRupees(hi)).append(". ");
        b.append(PRICE_DISCLAIMER).append(' ');
        if (medDisclaimer != null) b.append(medDisclaimer);
        return b.toString().trim();
    }

    // ---------------------------------------------------------------- "cheapest" / "most expensive" answers
    /** Result of rankByPrice / rankForQuestion: the ordered list and how it was ordered. */
    public static final class Ranked {
        public final List<PriceItem> items;
        public final boolean perUnit;       // ordered by price per tablet/capsule (else by pack price)
        public final boolean singleOnly;    // combination products were left out
        public final int considered;        // how many listings were ranked
        Ranked(List<PriceItem> items, boolean perUnit, boolean singleOnly, int considered) {
            this.items = items; this.perUnit = perUnit; this.singleOnly = singleOnly; this.considered = considered;
        }
    }

    /**
     * For "cheapest paracetamol": keeps only products without a combination of ingredients ("A + B"), because a pill that also
     * contains ibuprofen is not the same thing. Only applied when it leaves at least 3 products; otherwise the input list itself is returned.
     */
    public static List<PriceItem> singleIngredientOnly(List<PriceItem> in) {
        List<PriceItem> r = new ArrayList<>();
        for (PriceItem it : in) if (!it.comp.contains("+")) r.add(it);
        return (r.size() >= 3 && r.size() < in.size()) ? r : in;
    }

    /** Ranking used for spoken "cheapest / most expensive" questions: single-ingredient products first, then rankByPrice. */
    public static Ranked rankForQuestion(List<PriceItem> in, boolean cheapest) {
        List<PriceItem> base = singleIngredientOnly(in);
        Ranked r = rankByPrice(base, cheapest);
        return new Ranked(r.items, r.perUnit, base != in, base.size());
    }

    /**
     * Orders by price, lowest first when cheapest. When at least half of the listings are counted tablet/capsule packs,
     * the order is by price per tablet (the other listings are left out, because they cannot be compared); otherwise by pack price.
     */
    public static Ranked rankByPrice(List<PriceItem> in, final boolean cheapest) {
        List<PriceItem> counted = new ArrayList<>();
        for (PriceItem it : in) if (unitsInPack(it) > 0) counted.add(it);
        final boolean unit = !in.isEmpty() && counted.size() * 2 >= in.size();
        List<PriceItem> r = new ArrayList<>(unit ? counted : in);
        final boolean u = unit;
        Collections.sort(r, new Comparator<PriceItem>() {
            @Override public int compare(PriceItem a, PriceItem b) {
                double x = u ? perUnit(a) : a.mrp, y = u ? perUnit(b) : b.mrp;
                int c = cheapest ? Double.compare(x, y) : Double.compare(y, x);
                return c != 0 ? c : a.key.compareTo(b.key);
            }
        });
        return new Ranked(r, unit, false, in.size());
    }

    /** Bullet lines for a card: "• Name: ₹12 · strip of 10 tablets (≈ ₹1.20 per tablet), Maker". */
    public static String listText(List<PriceItem> items, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < items.size() && i < n; i++) {
            PriceItem it = items.get(i);
            if (b.length() > 0) b.append('\n');
            b.append("\u2022 ").append(it.name).append(": ").append(listLine(it));
            if (!it.maker.isEmpty()) b.append(", ").append(it.maker);
        }
        return b.toString();
    }

    /** Spoken version of the first n items (no symbols). */
    public static String rankSpeech(List<PriceItem> items, int n, boolean perUnit) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < items.size() && i < n; i++) {
            PriceItem it = items.get(i);
            if (i > 0) b.append(". ");
            b.append(MedSpeech.speakable(it.name)).append(", ");
            if (perUnit && perUnit(it) > 0) b.append(speakRupees(Math.round(perUnit(it) * 100) / 100.0)).append(" per ").append(perUnitWord(it));
            else b.append(speakRupees(it.mrp));
            if (!it.pack.isEmpty()) b.append(", ").append(MedSpeech.speakable(it.pack));
            if (!it.maker.isEmpty()) b.append(", made by ").append(MedSpeech.speakable(it.maker));
        }
        return b.toString();
    }

    // ---------------------------------------------------------------- "Would you like more?" pages
    /** Numbered lines for items from..to-1 (numbers continue from the first page): "6. Name: ₹12 · pack, Maker". */
    public static String listTextFrom(List<PriceItem> items, int from, int to) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < items.size() && i < to; i++) {
            PriceItem it = items.get(i);
            if (b.length() > 0) b.append('\n');
            b.append(i + 1).append(". ").append(it.name).append(": ").append(listLine(it));
            if (!it.maker.isEmpty()) b.append(", ").append(it.maker);
        }
        return b.toString();
    }

    /**
     * The pages after the first {@code pageSize} items: {screen text, text to read aloud}. footerScreen is added to every page,
     * footerSpoken only to the last one (so the spoken disclaimer is not repeated every time). Empty when everything fits on the first page.
     */
    public static List<String[]> morePages(List<PriceItem> items, int pageSize, int maxPages, boolean perUnit, String heading,
                                           String footerScreen, String footerSpoken) {
        List<String[]> out = new ArrayList<>();
        int pages = (int) Math.ceil(Math.max(0, items.size() - pageSize) / (double) pageSize);
        pages = Math.min(pages, maxPages);
        for (int p = 1; p <= pages; p++) {
            int from = p * pageSize, to = Math.min(items.size(), from + pageSize);
            String screen = heading + " (" + (from + 1) + " to " + to + " of " + items.size() + ")\n\n" + listTextFrom(items, from, to)
                    + (footerScreen == null || footerScreen.isEmpty() ? "" : "\n\n" + footerScreen);
            StringBuilder say = new StringBuilder("More listings. ");
            List<PriceItem> slice = items.subList(from, to);
            say.append(rankSpeech(slice, slice.size(), perUnit)).append('.');
            if (p == pages && footerSpoken != null && !footerSpoken.isEmpty()) say.append(' ').append(footerSpoken);
            out.add(new String[]{screen, say.toString()});
        }
        return out;
    }
}
