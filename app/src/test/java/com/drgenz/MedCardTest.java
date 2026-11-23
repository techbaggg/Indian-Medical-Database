package com.drgenz;

import static org.junit.Assert.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class MedCardTest {
    static final String MED = "Medical disclaimer.";
    static final String PRICE = "Price disclaimer.";

    static Map<String, String> dolo() {
        Map<String, String> m = new HashMap<>();
        m.put("name", "Dolo 650 Tablet");
        m.put("use0", " Pain relief"); m.put("use1", "Treatment of Fever");
        m.put("sideEffect0", "Stomach pain"); m.put("sideEffect1", "Nausea"); m.put("sideEffect2", "Vomiting");
        m.put("Therapeutic Class", "PAIN ANALGESICS"); m.put("Action Class", "Analgesic & Antipyretic-PCM");
        m.put("Chemical Class", "P-Aminophenol Derivative"); m.put("Habit Forming", "No");
        m.put("substitute0", "Algina 650 Tablet");
        return m;
    }

    static PriceItem doloPrice() { return new PriceItem("Dolo 650 Tablet", 32.13, "strip of 15 tablets", false, "Micro Labs Ltd", "Paracetamol (650mg)"); }

    @Test public void fullCardHasUsesCompositionSideEffectsAndPrice() {
        MedCard.Card c = MedCard.build("Dolo 650 Tablet", dolo(), doloPrice(), 3, 30.0, 35.0, MED, PRICE);
        assertTrue(c.screen.contains("Used for: Pain relief, Treatment of Fever"));
        assertTrue(c.screen.contains("Chemical composition: Paracetamol (650mg)"));
        assertTrue(c.screen.contains("Side effects: Stomach pain, Nausea, Vomiting"));
        assertTrue(c.screen.contains("Therapeutic class: PAIN ANALGESICS"));
        assertTrue(c.screen.contains("Habit forming: No"));
        assertTrue(c.screen.contains("Substitutes: Algina 650 Tablet"));
        assertTrue(c.screen.contains("MRP: \u20B932.13"));
        assertTrue(c.screen.contains("Manufacturer: Micro Labs Ltd"));
        assertTrue(c.screen.contains("listed 3 times"));
        assertTrue(c.screen.endsWith(MED + "  " + PRICE));
    }

    @Test public void compositionIsShownOnlyOnceNotAlsoAsIngredientsInThePriceBlock() {
        MedCard.Card c = MedCard.build("Dolo 650 Tablet", dolo(), doloPrice(), 1, 32.13, 32.13, MED, PRICE);
        assertFalse(c.screen.contains("Ingredients:"));
        int first = c.screen.indexOf("Paracetamol (650mg)");
        assertEquals(first, c.screen.lastIndexOf("Paracetamol (650mg)"));
    }

    @Test public void spokenTextCoversUsesCompositionSideEffectsAndPrice() {
        MedCard.Card c = MedCard.build("Dolo 650 Tablet", dolo(), doloPrice(), 1, 32.13, 32.13, MED, PRICE);
        assertTrue(c.spoken.contains("It is used for pain relief and treatment of Fever"));
        assertTrue(c.spoken.contains("Its chemical composition is Paracetamol, 650 milligrams"));
        assertTrue(c.spoken.contains("Common side effects include stomach pain, nausea, and vomiting"));
        assertTrue(c.spoken.contains("The listed price is 32 rupees and 13 paise"));
        assertTrue(c.spoken.contains("Made by Micro Labs Ltd"));
        assertTrue(c.spoken.contains(PRICE));
    }

    @Test public void catalogueOnlyMedicineSaysPlainlyThatNoPriceOrCompositionWasFound() {
        MedCard.Card c = MedCard.build("Dolo 650 Tablet", dolo(), null, 0, 0, 0, MED, PRICE);
        assertTrue(c.screen.contains("Used for: Pain relief"));
        assertTrue(c.screen.contains("Chemical composition: not given in the price list for this brand."));
        assertTrue(c.screen.contains("Chemical class: P-Aminophenol Derivative."));
        assertTrue(c.screen.contains("Price: not found in the Indian Medicine Prices list"));
        assertFalse(c.screen.contains("MRP"));
        assertFalse(c.screen.contains(PRICE));          // no price shown, so no price disclaimer
    }

    @Test public void priceOnlyMedicineNeverInventsUsesOrSideEffectsAndPointsToTheIngredient() {
        PriceItem p = new PriceItem("Xyz Plus Tablet", 50, "strip of 10 tablets", true, "Maker", "Paracetamol (500mg) + Caffeine (30mg)");
        MedCard.Card c = MedCard.build("Xyz Plus Tablet", null, p, 1, 50, 50, MED, PRICE);
        assertTrue(c.screen.contains("Used for: not listed in the medicine catalogue for this exact brand."));
        assertTrue(c.screen.contains("Side effects: not listed in the medicine catalogue for this exact brand."));
        assertTrue(c.screen.contains("Chemical composition: Paracetamol (500mg) + Caffeine (30mg)"));
        assertTrue(c.screen.contains("MRP: \u20B950"));
        assertTrue(c.screen.contains("search \"Paracetamol\" in the Indian Medical Database"));
        assertFalse(c.screen.contains("Therapeutic class"));
    }

    @Test public void emptyAndNaFieldsAreSkipped() {
        Map<String, String> m = new HashMap<>();
        m.put("name", "Abc"); m.put("use0", "NA"); m.put("sideEffect0", ""); m.put("Therapeutic Class", "NA"); m.put("Habit Forming", "");
        MedCard.Card c = MedCard.build("Abc", m, null, 0, 0, 0, MED, PRICE);
        assertTrue(c.screen.contains("Used for: not listed in the catalogue."));
        assertTrue(c.screen.contains("Side effects: not listed in this record; this does not mean there are none."));
        assertFalse(c.screen.contains("Therapeutic class"));
        assertFalse(c.screen.contains("Habit forming"));
    }

    @Test public void catalogueOnlyNamesGetCapitalsAndThePriceListSpellingWinsOtherwise() {
        Map<String, String> m = new HashMap<>(); m.put("name", "dolo 650 tablet");
        assertEquals("Dolo 650 Tablet", MedCard.build("x", m, null, 0, 0, 0, MED, PRICE).title);
        assertEquals("Dolo 650 Tablet", MedCard.build("x", m, doloPrice(), 1, 1, 1, MED, PRICE).title);
        assertEquals("Azithral-500 XL Tablet", MedCard.tidyName("Azithral-500 XL Tablet"));
        assertEquals("Vitamin-C Tablet (Pro)", MedCard.tidyName("vitamin-c tablet (pro)"));
    }

    @Test public void substituteBrandNamesKeepTheirCapitalsWhenSpoken() {
        MedCard.Card c = MedCard.build("Dolo 650 Tablet", dolo(), doloPrice(), 1, 1, 1, MED, PRICE);
        assertTrue(c.spoken.contains("Listed substitutes are Algina 650 Tablet"));
    }

    @Test public void firstIngredientIsTheNameBeforeTheStrength() {
        assertEquals("Paracetamol", MedCard.firstIngredient("Paracetamol (650mg)"));
        assertEquals("Paracetamol", MedCard.firstIngredient("Paracetamol (500mg) + Caffeine (30mg)"));
        assertEquals("Vitamin C", MedCard.firstIngredient("Vitamin C"));
        assertEquals("", MedCard.firstIngredient(""));
        assertEquals("", MedCard.firstIngredient(null));
    }
}
