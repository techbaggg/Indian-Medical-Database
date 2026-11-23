package com.drgenz;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns medicines into list entries with manufacturer, strength, pack and price where the price list has them
 * (pure Java, unit-tested). An entry is {name, detail lines joined for the screen, detail to read aloud}.
 */
public final class MedList {
    private MedList() { }

    /** Of several listings with the same name, the one with the most information (maker, strength, pack), then the lowest price. */
    public static PriceItem pick(List<PriceItem> listings) {
        PriceItem best = null; int bestScore = -1;
        if (listings == null) return null;
        for (PriceItem p : listings) {
            int score = (p.maker.isEmpty() ? 0 : 1) + (p.comp.isEmpty() ? 0 : 1) + (p.pack.isEmpty() ? 0 : 1);
            if (score > bestScore || (score == bestScore && p.mrp < best.mrp)) { best = p; bestScore = score; }
        }
        return best;
    }

    /** One list entry. {@code p} may be null (not in the price list); {@code type} may be empty. */
    public static String[] entry(String name, String type, PriceItem p) {
        List<String> screen = new ArrayList<>(), say = new ArrayList<>();
        if (p != null) {
            if (!p.maker.isEmpty()) { screen.add("Manufacturer: " + p.maker); say.add("made by " + MedSpeech.speakable(p.maker)); }
            if (!p.comp.isEmpty()) { screen.add("Strength: " + p.comp); say.add("strength " + MedSpeech.speakable(p.comp)); }
            if (!p.pack.isEmpty()) { screen.add("Pack: " + p.pack); say.add("pack " + MedSpeech.speakable(p.pack)); }
            screen.add("MRP: " + PriceLogic.rupees(p.mrp)); say.add("price " + PriceLogic.speakRupees(p.mrp));
        }
        if (type != null && !type.isEmpty()) { screen.add("Type: " + type); say.add("type " + MedSpeech.speakable(type)); }
        return new String[]{name, String.join("\n    ", screen), String.join(", ", say)};
    }

    /**
     * Entries for {name, type} candidates: tablets and capsules first, then the other forms; inside each group the ones found in the
     * price list come first, otherwise the original order.
     */
    public static List<String[]> entries(List<String[]> candidates, Map<String, List<PriceItem>> prices) {
        List<String[]> tab = new ArrayList<>(), tabNoPrice = new ArrayList<>(), other = new ArrayList<>(), otherNoPrice = new ArrayList<>();
        for (String[] c : candidates) {
            PriceItem p = prices == null ? null : pick(prices.get(PriceLogic.norm(c[0])));
            boolean solid = MedOrder.formRank(c[0] + (p == null ? "" : " " + p.pack)) == 0;
            String[] e = entry(c[0], c[1], p);
            if (solid) (p != null ? tab : tabNoPrice).add(e); else (p != null ? other : otherNoPrice).add(e);
        }
        tab.addAll(tabNoPrice); tab.addAll(other); tab.addAll(otherNoPrice);
        return tab;
    }

    /** True when at least one entry of the candidate list has a price. */
    public static boolean anyPriced(List<String[]> candidates, Map<String, List<PriceItem>> prices) {
        if (prices == null) return false;
        for (String[] c : candidates) if (pick(prices.get(PriceLogic.norm(c[0]))) != null) return true;
        return false;
    }
}
