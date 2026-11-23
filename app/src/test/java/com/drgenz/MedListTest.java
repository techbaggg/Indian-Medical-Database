package com.drgenz;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class MedListTest {
    static PriceItem p(String name, double mrp, String pack, String maker, String comp) { return new PriceItem(name, mrp, pack, true, maker, comp); }

    @Test public void pickPrefersTheListingWithMostInformationThenTheLowestPrice() {
        PriceItem bare = p("X", 5, "", "", "");
        PriceItem full = p("X", 50, "strip of 10 tablets", "Maker A", "Drug (500mg)");
        PriceItem fullCheap = p("X", 40, "strip of 10 tablets", "Maker B", "Drug (500mg)");
        assertSame(fullCheap, MedList.pick(Arrays.asList(bare, full, fullCheap)));
        assertNull(MedList.pick(null));
        assertNull(MedList.pick(new ArrayList<PriceItem>()));
    }

    @Test public void entryShowsManufacturerStrengthPackPriceAndType() {
        String[] e = MedList.entry("Dolo 650 Tablet", "Analgesic", p("Dolo 650 Tablet", 32.13, "strip of 15 tablets", "Micro Labs Ltd", "Paracetamol (650mg)"));
        assertEquals("Dolo 650 Tablet", e[0]);
        assertEquals("Manufacturer: Micro Labs Ltd\n    Strength: Paracetamol (650mg)\n    Pack: strip of 15 tablets\n    MRP: \u20B932.13\n    Type: Analgesic", e[1]);
        assertTrue(e[2].contains("made by Micro Labs Ltd"));
        assertTrue(e[2].contains("strength Paracetamol, 650 milligrams"));
        assertTrue(e[2].contains("price 32 rupees and 13 paise"));
        assertTrue(e[2].endsWith("type Analgesic"));
    }

    @Test public void entryWithoutPriceListingOrTypeIsJustTheKnownParts() {
        assertEquals("Type: Cough", MedList.entry("A", "Cough", null)[1]);
        assertEquals("", MedList.entry("A", "", null)[1]);
        assertEquals("MRP: \u20B910", MedList.entry("A", "", p("A", 10, "", "", ""))[1]);
    }

    @Test public void tabletsAndCapsulesComeBeforeSyrupsEvenWhenTheSyrupIsPricedAndTheTabletIsNot() {
        List<String[]> cands = Arrays.asList(new String[]{"Calpol Oral Suspension", "T1"}, new String[]{"Dolo 650 Tablet", "T2"}, new String[]{"Pyrigesic Syrup", "T3"}, new String[]{"Crocin Capsule", "T4"});
        Map<String, List<PriceItem>> prices = new HashMap<>();
        prices.put("calpol oral suspension", Arrays.asList(p("Calpol Oral Suspension", 50, "bottle of 60 ml", "G", "Paracetamol (125mg/5ml)")));
        prices.put("pyrigesic syrup", Arrays.asList(p("Pyrigesic Syrup", 40, "bottle of 60 ml", "C", "Paracetamol (125mg/5ml)")));
        prices.put("dolo 650 tablet", Arrays.asList(p("Dolo 650 Tablet", 30, "strip of 15 tablets", "M", "Paracetamol (650mg)")));
        List<String[]> e = MedList.entries(cands, prices);
        assertEquals("Dolo 650 Tablet", e.get(0)[0]);        // tablet, priced
        assertEquals("Crocin Capsule", e.get(1)[0]);         // capsule, no price: still before every syrup
        assertEquals("Calpol Oral Suspension", e.get(2)[0]);
        assertEquals("Pyrigesic Syrup", e.get(3)[0]);
    }

    @Test public void pricedMedicinesComeFirstInTheirOriginalOrder() {
        List<String[]> cands = Arrays.asList(new String[]{"Alpha Syrup", "T1"}, new String[]{"Beta Syrup", "T2"}, new String[]{"Gamma Syrup", "T3"}, new String[]{"Delta Syrup", "T4"});
        Map<String, List<PriceItem>> prices = new HashMap<>();
        prices.put("gamma syrup", Arrays.asList(p("Gamma Syrup", 90, "bottle of 100 ml", "G Ltd", "Drug (5mg/5ml)")));
        prices.put("beta syrup", Arrays.asList(p("Beta Syrup", 60, "bottle of 60 ml", "B Ltd", "Drug (2mg/5ml)")));
        List<String[]> e = MedList.entries(cands, prices);
        assertEquals(4, e.size());
        assertEquals("Beta Syrup", e.get(0)[0]);
        assertEquals("Gamma Syrup", e.get(1)[0]);
        assertEquals("Alpha Syrup", e.get(2)[0]);
        assertEquals("Delta Syrup", e.get(3)[0]);
        assertTrue(MedList.anyPriced(cands, prices));
        assertFalse(MedList.anyPriced(cands, new HashMap<String, List<PriceItem>>()));
        assertFalse(MedList.anyPriced(cands, null));
        assertEquals(4, MedList.entries(cands, null).size());
    }

    @Test public void sideEffectsAreAddedToTheEntryOnScreenAndInSpeech() {
        String[] e = MedList.entry("Dolo 650 Tablet", "Analgesic", null);
        String[] w = MedList.withSideEffects(e, new String[]{"Stomach pain", "", "Nausea", "NA", "Nausea", "Vomiting"}, 4);
        assertEquals("Type: Analgesic\n    Side effects: Stomach pain, Nausea, Vomiting", w[1]);
        assertEquals("type Analgesic, side effects stomach pain, nausea, and vomiting".replace("stomach", "Stomach").replace("nausea", "Nausea").replace("vomiting", "Vomiting"), w[2]);
    }

    @Test public void onlyTheFirstFewSideEffectsAreListedAndMoreIsMentioned() {
        String[] w = MedList.withSideEffects(MedList.entry("A", "", null), new String[]{"a1", "a2", "a3", "a4", "a5"}, 4);
        assertEquals("Side effects: a1, a2, a3, a4 and more", w[1]);
        assertTrue(w[2].endsWith("and more"));
    }

    @Test public void noSideEffectsLeavesTheEntryUnchanged() {
        String[] e = MedList.entry("A", "Cough", null);
        assertSame(e, MedList.withSideEffects(e, null, 4));
        assertSame(e, MedList.withSideEffects(e, new String[]{"", "NA", null}, 4));
    }

    @Test public void entriesUseTheSideEffectsOfEachMedicine() {
        java.util.Map<String, String[]> sides = new HashMap<>();
        sides.put("dolo 650 tablet", new String[]{"Nausea"});
        List<String[]> out = MedList.entries(Arrays.asList(new String[]{"Dolo 650 Tablet", "Analgesic"}, new String[]{"Other Tablet", ""}), null, sides);
        assertTrue(out.get(0)[1].contains("Side effects: Nausea"));
        assertFalse(out.get(1)[1].contains("Side effects"));
    }
}
