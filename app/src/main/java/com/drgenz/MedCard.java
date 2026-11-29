package com.drgenz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ONE details card for every medicine, whichever screen it was opened from (Indian Medical Database, Indian Medicine
 * Prices, voice assistant, illness list). Both screens therefore show the same information, in the same order:
 *
 *   1. what it is used for (illness / condition)
 *   2. chemical composition (active ingredients with strengths)
 *   3. side effects
 *   4. classes, habit forming, substitutes
 *   5. price, pack, manufacturer
 *
 * The medicine catalogue record (uses, side effects, classes) and the price listing (composition, price, pack, maker)
 * come from two different data files and only about half of the names exist in both, so either part may be missing.
 * A missing part is said plainly; it is never guessed. Pure Java (no Android classes) so it can be unit-tested.
 */
public final class MedCard {
    private MedCard() { }

    /** Text for the screen (3 tabs) and the sentences to read aloud. */
    public static final class Card {
        public final String title, screen, spoken, safetyText, safetySpoken, pharmacologyText, composition, comboWarning;
        Card(String title, String screen, String spoken) {
            this(title, screen, spoken, "", "", "", "", "");
        }
        Card(String title, String screen, String spoken, String safetyText, String safetySpoken, String pharmacologyText) {
            this(title, screen, spoken, safetyText, safetySpoken, pharmacologyText, "", "");
        }
        Card(String title, String screen, String spoken, String safetyText, String safetySpoken, String pharmacologyText, String composition, String comboWarning) {
            this.title = title;
            this.screen = screen;
            this.spoken = spoken;
            this.safetyText = safetyText;
            this.safetySpoken = safetySpoken;
            this.pharmacologyText = pharmacologyText;
            this.composition = composition == null ? "" : composition;
            this.comboWarning = comboWarning == null ? "" : comboWarning;
        }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }

    private static boolean isNA(String s) {
        String t = nz(s);
        return t.isEmpty() || t.equalsIgnoreCase("NA") || t.equalsIgnoreCase("N/A") || t.equals("-");
    }

    private static List<String> gather(Map<String, String> m, String prefix, int count) {
        List<String> out = new ArrayList<>();
        if (m == null) return out;
        for (int i = 0; i < count; i++) {
            String v = nz(m.get(prefix + i));
            if (!v.isEmpty() && !isNA(v) && !out.contains(v)) out.add(v);
        }
        return out;
    }

    private static List<String> speakAll(List<String> items, boolean lowerFirst) {
        List<String> out = new ArrayList<>();
        for (String s : items) {
            String v = MedSpeech.speakable(s);
            if (lowerFirst && v.length() > 1 && Character.isUpperCase(v.charAt(0)) && Character.isLowerCase(v.charAt(1))) v = Character.toLowerCase(v.charAt(0)) + v.substring(1);
            if (!v.isEmpty() && !out.contains(v)) out.add(v);
        }
        return out;
    }

    /** The catalogue stores names in lower case ("dolo 650 tablet"); show them with capitals. Mixed-case names are left as they are. */
    static String tidyName(String n) {
        String t = nz(n);
        if (t.isEmpty() || !t.equals(t.toLowerCase(Locale.ROOT))) return t;
        StringBuilder b = new StringBuilder(t.length());
        boolean start = true;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            b.append(start ? Character.toUpperCase(c) : c);
            start = (c == ' ' || c == '-' || c == '/' || c == '(');
        }
        return b.toString();
    }

    private static String join(List<String> items) {
        StringBuilder b = new StringBuilder();
        for (String s : items) { if (b.length() > 0) b.append(", "); b.append(s); }
        return b.toString();
    }

    private static String sentence(String s) {
        String t = s.trim();
        if (t.isEmpty()) return "";
        char last = t.charAt(t.length() - 1);
        return (last == '.' || last == '!' || last == '?') ? t + " " : t + ". ";
    }

    /** "Paracetamol (650mg) + Caffeine (50mg)" gives "Paracetamol"; "" when there is no composition. */
    static String firstIngredient(String comp) {
        String c = nz(comp);
        if (c.isEmpty()) return "";
        int plus = c.indexOf(" + ");
        if (plus > 0) c = c.substring(0, plus);
        int br = c.indexOf('(');
        if (br > 0) c = c.substring(0, br);
        return c.trim();
    }

    /**
     * @param name       medicine name (used when both {@code rec} and {@code p} are missing a name)
     * @param rec        catalogue record (uses, side effects, classes ...) or null when the name is not in the catalogue
     * @param p          price listing (composition, price, pack, maker) or null when the name is not in the price list
     * @param sameCount  how many price listings carry exactly this name (0 or 1 = nothing to mention)
     * @param lo, hi     lowest and highest MRP of those listings
     * @param medDisclaimer   medical disclaimer (screen and speech)
     * @param priceDisclaimer price disclaimer, added only when a price is shown
     */
    public static Card build(String name, Map<String, String> rec, PriceItem p, int sameCount, double lo, double hi,
                             String medDisclaimer, String priceDisclaimer) {
        return build(name, rec, p, sameCount, lo, hi, medDisclaimer, priceDisclaimer, null);
    }

    public static Card build(String name, Map<String, String> rec, PriceItem p, int sameCount, double lo, double hi,
                             String medDisclaimer, String priceDisclaimer, List<ClinicalMonograph.Entry> monographs) {
        return build(name, rec, p, sameCount, lo, hi, medDisclaimer, priceDisclaimer, monographs, "");
    }

    public static Card build(String name, Map<String, String> rec, PriceItem p, int sameCount, double lo, double hi,
                             String medDisclaimer, String priceDisclaimer, List<ClinicalMonograph.Entry> monographs, String comboWarning) {
        String title = p != null ? nz(p.name) : "";
        if (title.isEmpty()) title = nz(rec == null ? null : rec.get("name"));
        if (title.isEmpty()) title = nz(name);
        title = tidyName(title);

        StringBuilder scr = new StringBuilder(), say = new StringBuilder();
        scr.append(title).append("\n");
        say.append(sentence(MedSpeech.speakable(title)));

        // ---- 1. used for (illness / condition)
        List<String> uses = gather(rec, "use", 5);
        if (!uses.isEmpty()) {
            scr.append("\nUsed for: ").append(join(uses)).append("\n");
            say.append(sentence("It is used for " + MedSpeech.list(speakAll(uses, true))));
        } else {
            String fdaInd = "";
            String fdaIndKey = "";
            if (monographs != null) {
                for (ClinicalMonograph.Entry m : monographs) {
                    if (!m.fdaIndications.isEmpty()) { fdaInd = m.fdaIndications; fdaIndKey = tidyName(m.key); break; }
                }
            }
            if (!fdaInd.isEmpty()) {
                scr.append("\nIndications (FDA Reference for ").append(fdaIndKey).append("): ").append(fdaInd).append("\n");
                say.append(sentence("FDA approved indications reference for " + MedSpeech.speakable(fdaIndKey) + " are shown on screen"));
            } else if (rec == null) {
                scr.append("\nUsed for: not listed in the medicine catalogue for this exact brand.\n");
            } else {
                scr.append("\nUsed for: not listed in the catalogue.\n");
            }
        }

        // ---- 2. chemical composition
        String comp = p == null ? "" : p.comp;
        String chem = nz(rec == null ? null : rec.get("Chemical Class"));
        if (!comp.isEmpty()) {
            scr.append("\nChemical composition: ").append(comp).append("\n");
            say.append(sentence("Its chemical composition is " + MedSpeech.speakable(comp)));
        } else {
            scr.append("\nChemical composition: not given in the price list for this brand.");
            if (!isNA(chem)) scr.append(" Chemical class: ").append(chem).append(".");
            scr.append("\n");
            if (!isNA(chem)) say.append(sentence("Its chemical class is " + MedSpeech.speakable(chem)));
        }

        // ---- 3. side effects
        List<String> side = gather(rec, "sideEffect", 42);
        if (!side.isEmpty()) {
            scr.append("\nSide effects: ").append(join(side)).append("\n");
            say.append(sentence("Common side effects include " + MedSpeech.list(speakAll(side, true))));
        } else {
            String fdaSide = "";
            String fdaSideKey = "";
            if (monographs != null) {
                for (ClinicalMonograph.Entry m : monographs) {
                    if (!m.sideEffects.isEmpty()) { fdaSide = m.sideEffects; fdaSideKey = tidyName(m.key); break; }
                }
            }
            if (!fdaSide.isEmpty()) {
                scr.append("\nSide effects (clinical reference for ").append(fdaSideKey).append("): ").append(fdaSide).append("\n");
                say.append(sentence("Clinical reference side effects for " + MedSpeech.speakable(fdaSideKey) + " are shown on screen"));
            } else if (rec == null) {
                scr.append("\nSide effects: not listed in the medicine catalogue for this exact brand.\n");
                say.append("Side effects are not listed for this brand. ");
            } else {
                scr.append("\nSide effects: not listed in this record; this does not mean there are none.\n");
                say.append("No side effects are listed for this medicine in the database. ");
            }
        }

        // ---- 4. classes, habit forming, substitutes
        if (rec != null) {
            String ther = nz(rec.get("Therapeutic Class"));
            if (!isNA(ther)) {
                String t = (ther.length() > 4 && ther.equals(ther.toUpperCase(Locale.ROOT))) ? ther.toLowerCase(Locale.ROOT) : ther;
                scr.append("\nTherapeutic class: ").append(ther);
                say.append(sentence("It belongs to the " + MedSpeech.speakable(t) + " therapeutic class"));
            }
            String action = nz(rec.get("Action Class"));
            if (!isNA(action)) {
                scr.append("\nAction class: ").append(MedCondition.groupLabel(action));
                say.append(sentence("Its action class is " + MedSpeech.speakable(MedCondition.groupLabel(action))));
            }
            if (!comp.isEmpty() && !isNA(chem)) scr.append("\nChemical class: ").append(chem);
            String habit = nz(rec.get("Habit Forming"));
            if (habit.equalsIgnoreCase("yes")) { scr.append("\nHabit forming: Yes"); say.append("This medicine is habit forming. "); }
            else if (habit.equalsIgnoreCase("no")) { scr.append("\nHabit forming: No"); say.append("This medicine is not habit forming. "); }
            List<String> subs = gather(rec, "substitute", 5);
            if (!subs.isEmpty()) {
                subs.sort((s1, s2) -> Integer.compare(BrandTierRanker.getBrandTier(s1), BrandTierRanker.getBrandTier(s2)));
                scr.append("\nSubstitutes: ").append(join(subs));
                say.append(sentence("Listed substitutes are " + MedSpeech.list(speakAll(subs, false))));
            }
            scr.append("\n");
        }

        // ---- 5. price, pack, manufacturer
        if (p != null) {
            scr.append("\nPrice\n").append(withoutIngredients(PriceLogic.cardText(p, sameCount, lo, hi))).append("\n");
            say.append(sentence(priceSpeech(p, sameCount, lo, hi)));
        } else {
            scr.append("\nPrice: not found in the Indian Medicine Prices list for this name.\n");
            say.append("No price is listed for this name. ");
        }

        // ---- when the brand is not in the catalogue, point to the ingredient
        if (rec == null) {
            String ing = firstIngredient(comp);
            if (!ing.isEmpty()) {
                scr.append("\nTip: search \"").append(ing).append("\" in the Indian Medical Database to see uses and side effects of that ingredient.\n");
                say.append(sentence("To hear uses and side effects, search for " + MedSpeech.speakable(ing) + " in the Indian Medical Database"));
            }
        }

        // ---- 6. supplemental clinical sections (Overview dosing/routes, Safety & Special Populations, Pharmacology & Codes)
        StringBuilder safetyScr = new StringBuilder();
        StringBuilder safetySay = new StringBuilder();
        StringBuilder pharmScr = new StringBuilder();

        if (monographs != null && !monographs.isEmpty()) {
            StringBuilder overviewDosing = new StringBuilder();
            for (ClinicalMonograph.Entry m : monographs) {
                String label = tidyName(m.key);
                if (!m.standardRoutes.isEmpty() || !m.standardForms.isEmpty() || !m.dosage.isEmpty()) {
                    overviewDosing.append("• ").append(label).append("\n");
                    if (!m.standardRoutes.isEmpty()) overviewDosing.append("  Standard routes (UK dm+d): ").append(m.standardRoutes).append("\n");
                    if (!m.standardForms.isEmpty()) overviewDosing.append("  Standard forms (UK dm+d): ").append(m.standardForms).append("\n");
                    if (!m.dosage.isEmpty()) overviewDosing.append("  Dosage & administration (FDA): ").append(m.dosage).append("\n");
                }

                if (!m.warnings.isEmpty() || !m.pregnancy.isEmpty() || !m.nursingMothers.isEmpty()
                        || !m.pediatricUse.isEmpty() || !m.geriatricUse.isEmpty()
                        || !m.interactions.isEmpty() || !m.overdosage.isEmpty()) {
                    safetyScr.append("• ").append(label).append("\n");
                    safetySay.append(sentence("Safety warnings for " + MedSpeech.speakable(label)));
                    if (!m.warnings.isEmpty()) {
                        safetyScr.append("  Warnings & contraindications: ").append(m.warnings).append("\n");
                        safetySay.append(sentence(MedSpeech.speakable(m.warnings)));
                    }
                    if (!m.pregnancy.isEmpty()) safetyScr.append("  Pregnancy: ").append(m.pregnancy).append("\n");
                    if (!m.nursingMothers.isEmpty()) safetyScr.append("  Lactation (Nursing Mothers): ").append(m.nursingMothers).append("\n");
                    if (!m.pediatricUse.isEmpty()) safetyScr.append("  Pediatric use: ").append(m.pediatricUse).append("\n");
                    if (!m.geriatricUse.isEmpty()) safetyScr.append("  Geriatric use: ").append(m.geriatricUse).append("\n");
                    if (!m.interactions.isEmpty()) safetyScr.append("  Drug interactions: ").append(m.interactions).append("\n");
                    if (!m.overdosage.isEmpty()) safetyScr.append("  Overdosage: ").append(m.overdosage).append("\n");
                    safetyScr.append("\n");
                }

                if (!m.mechanism.isEmpty() || !m.monitoring.isEmpty() || !m.snomedVtmid.isEmpty()) {
                    pharmScr.append("• ").append(label).append("\n");
                    if (!m.mechanism.isEmpty()) pharmScr.append("  Mechanism of action: ").append(m.mechanism).append("\n");
                    if (!m.monitoring.isEmpty()) pharmScr.append("  Lab monitoring & counseling: ").append(m.monitoring).append("\n");
                    if (!m.snomedVtmid.isEmpty()) pharmScr.append("  SNOMED CT VTMID (UK NHS dm+d): ").append(m.snomedVtmid).append("\n");
                    pharmScr.append("\n");
                }
            }
            if (overviewDosing.length() > 0) {
                scr.append("\nClinical Dosing & Standard Routes (by Active Ingredient)\n").append(overviewDosing);
            }
        }

        // ---- disclaimers
        scr.append("\n").append(nz(medDisclaimer));
        say.append("Confirm current prescribing information before clinical use. ").append(sentence(nz(medDisclaimer)));
        if (p != null && !nz(priceDisclaimer).isEmpty()) {
            scr.append("  ").append(priceDisclaimer);
            say.append(sentence(priceDisclaimer));
        }
        if (safetyScr.length() > 0) {
            safetyScr.append(nz(medDisclaimer));
            safetySay.append(sentence(nz(medDisclaimer)));
        }
        if (pharmScr.length() > 0) {
            pharmScr.append(nz(medDisclaimer));
        }
        String compStr = (p != null && !nz(p.comp).isEmpty()) ? p.comp : title;
        return new Card(title, scr.toString().trim(), say.toString().trim(),
                safetyScr.toString().trim(), safetySay.toString().trim(), pharmScr.toString().trim(),
                compStr, comboWarning);
    }

    /** The composition is already shown under "Chemical composition", so the price block does not repeat it. */
    static String withoutIngredients(String cardText) {
        StringBuilder b = new StringBuilder();
        for (String line : cardText.split("\n", -1)) {
            if (line.startsWith("Ingredients: ")) continue;
            if (b.length() > 0) b.append('\n');
            b.append(line);
        }
        return b.toString().trim();
    }

    /** Price sentences for text-to-speech: the price part of PriceLogic.speech without its own disclaimers. */
    static String priceSpeech(PriceItem it, int sameCount, double lo, double hi) {
        StringBuilder b = new StringBuilder();
        b.append("The listed price is ").append(PriceLogic.speakRupees(it.mrp)).append(". ");
        if (!it.pack.isEmpty()) b.append("Pack: ").append(MedSpeech.speakable(it.pack)).append(". ");
        if (!it.maker.isEmpty()) b.append("Made by ").append(MedSpeech.speakable(it.maker)).append(". ");
        if (sameCount > 1) b.append("The same name is listed ").append(sameCount).append(" times, from ")
                .append(PriceLogic.speakRupees(lo)).append(" to ").append(PriceLogic.speakRupees(hi)).append(". ");
        return b.toString().trim();
    }
}
