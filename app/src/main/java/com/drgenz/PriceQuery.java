package com.drgenz;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Understands spoken or typed price questions for the Indian Medicine Prices module (pure Java):
 * "price of Dolo 650", "how much is Augmentin 625 duo tablet", "cheapest paracetamol tablets", "most expensive insulin",
 * "paracetamol syrup under 100 rupees", "who makes Azithral 500", "cheaper alternative to Azithral 500".
 */
public final class PriceQuery {
    public static final int PRICE = 0, CHEAPEST = 1, COSTLIEST = 2, MAKER = 3, CHEAPER = 4;

    public final int intent;
    public final String term;      // medicine name or ingredient, form words and filler removed
    public final String form;      // "tablet", "syrup" ... or ""
    public final double maxPrice;  // 0 = no limit

    private PriceQuery(int intent, String term, String form, double maxPrice) {
        this.intent = intent; this.term = term; this.form = form; this.maxPrice = maxPrice;
    }

    private static final Pattern PRICE_WORDS = Pattern.compile(
            "\\b(price|prices|priced|pricing|cost|costs|costly|costliest|mrp|how much|cheap|cheaper|cheapest|expensive|priciest|rupees?|rs|inr)\\b|\u20B9");

    /** True when a question on the main Voice Assistant page is about money, so it goes to the price module. */
    public static boolean looksLikePrice(String spoken) {
        return spoken != null && PRICE_WORDS.matcher(spoken.toLowerCase(Locale.ROOT)).find();
    }

    private static final Pattern MAX1 = Pattern.compile(
            "\\b(?:under|below|less than|lesser than|within|upto|up to|at most|not more than|cheaper than|maximum|max)\\s*(?:rs\\s*|rupees?\\s*|inr\\s*)?(\\d+(?:\\.\\d+)?)(?:\\s*(?:rs|rupees?|inr))?\\b");
    private static final Pattern MAX2 = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s*(?:rs|rupees?|inr)\\s*(?:or less|or below|or under|maximum|max)\\b");
    private static final Pattern CHEAPER_ALT = Pattern.compile("\\b(?:cheaper|cheap|low cost|lower cost|lower price)\\s+(?:alternatives?|options?|substitutes?|versions?|brands?|generics?|medicines?)\\b|\\balternatives?\\b|\\bsubstitutes?\\b");
    private static final Pattern MAKER_P = Pattern.compile("\\b(?:who makes|who manufactures|who makes it|manufacturers?|made by|makers?|company|companies)\\b");
    private static final Pattern COSTLY_P = Pattern.compile("\\b(?:costliest|most expensive|highest price|highest cost|priciest|expensive)\\b");
    private static final Pattern CHEAP_P = Pattern.compile("\\b(?:cheapest|lowest price|lowest cost|least expensive|most affordable|cheaper|cheap)\\b");

    private static final Map<String, String[]> FORM_WORDS = new HashMap<>();
    static {
        FORM_WORDS.put("syrup", new String[]{"syrup", "syrups", "tonic", "tonics", "liquid", "liquids", "suspension", "suspensions"});
        FORM_WORDS.put("tablet", new String[]{"tablet", "tablets", "pill", "pills"});
        FORM_WORDS.put("capsule", new String[]{"capsule", "capsules"});
        FORM_WORDS.put("injection", new String[]{"injection", "injections", "injectable"});
        FORM_WORDS.put("drops", new String[]{"drop", "drops"});
        FORM_WORDS.put("cream", new String[]{"cream", "creams"});
        FORM_WORDS.put("ointment", new String[]{"ointment", "ointments"});
        FORM_WORDS.put("gel", new String[]{"gel", "gels"});
        FORM_WORDS.put("lotion", new String[]{"lotion", "lotions"});
        FORM_WORDS.put("spray", new String[]{"spray", "sprays"});
        FORM_WORDS.put("powder", new String[]{"powder", "powders", "sachet", "sachets"});
        FORM_WORDS.put("solution", new String[]{"solution", "solutions"});
    }

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "price", "prices", "priced", "pricing", "cost", "costs", "costly", "mrp", "much", "how", "what", "whats", "what's", "is", "are",
            "the", "of", "for", "a", "an", "to", "tell", "me", "about", "give", "show", "find", "search", "in", "on", "at", "rupees",
            "rupee", "rs", "inr", "medicine", "medicines", "drug", "drugs", "brand", "brands", "please", "can", "you", "i", "want", "need",
            "know", "get", "buy", "per", "any", "with", "indian", "india", "database", "than", "instead", "it", "its", "my", "do", "does",
            "this", "that", "and", "or", "less", "more", "alternative", "alternatives", "option", "options", "cheaper", "cheap", "cheapest",
            "costliest", "expensive", "highest", "lowest", "most", "least", "who", "makes", "made", "by", "substitute", "substitutes",
            "version", "versions", "generic", "generics", "lower", "low"));

    public static PriceQuery parse(String spoken) {
        String s = " " + (spoken == null ? "" : spoken.toLowerCase(Locale.ROOT)).replace("\u20B9", " rs ") + " ";
        s = s.replaceAll("[^a-z0-9. '\\-]", " ").replaceAll("(?<![0-9])\\.|\\.(?![0-9])", " ").replaceAll("\\s+", " ").trim();

        double max = 0;
        Matcher m = MAX1.matcher(s);
        if (m.find()) { max = Double.parseDouble(m.group(1)); s = (s.substring(0, m.start()) + " " + s.substring(m.end())).trim(); }
        else {
            m = MAX2.matcher(s);
            if (m.find()) { max = Double.parseDouble(m.group(1)); s = (s.substring(0, m.start()) + " " + s.substring(m.end())).trim(); }
        }

        int intent = PRICE;
        if (CHEAPER_ALT.matcher(s).find()) intent = CHEAPER;
        else if (MAKER_P.matcher(s).find()) intent = MAKER;
        else if (COSTLY_P.matcher(s).find()) intent = COSTLIEST;
        else if (CHEAP_P.matcher(s).find()) intent = CHEAPEST;
        else if (max > 0) intent = CHEAPEST;

        String form = MedCondition.parseForm(s);
        java.util.List<String> keep = new java.util.ArrayList<>();
        String[] formWords = form.isEmpty() ? new String[0] : FORM_WORDS.get(form);
        for (String w : s.split(" ")) {
            if (w.isEmpty() || STOP.contains(w)) continue;
            boolean isForm = false;
            for (String fw : formWords) if (fw.equals(w)) { isForm = true; break; }
            if (!isForm) keep.add(w);
        }
        String term = String.join(" ", keep).trim();
        return new PriceQuery(intent, term, form, max);
    }
}
