package com.drgenz;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;
import java.util.Map;
import org.junit.BeforeClass;
import org.junit.Test;

public class BannedCombinationsTest {

    private static Map<String, List<BannedCombinations.Rule>> rules;

    @BeforeClass
    public static void load() throws Exception {
        File f = new File("src/main/assets/banned_combinations.tsv");
        if (!f.exists()) f = new File("app/src/main/assets/banned_combinations.tsv");
        assertTrue("banned_combinations.tsv must exist", f.exists());
        try (FileInputStream in = new FileInputStream(f)) {
            rules = BannedCombinations.parseStream(in);
        }
        assertFalse(rules.isEmpty());
    }

    @Test
    public void singleMedicineShowsBannedComboWarningBanner() {
        String amoxWarn = BannedCombinations.getComboWarningText(rules, "Amoxycillin (500mg) + Clavulanic Acid (125mg)");
        assertTrue(amoxWarn.contains("**** WARNING: DO NOT TAKE WITH / BANNED COMBINATIONS ****"));
        assertTrue(amoxWarn.contains("Serratiopeptidase"));
        assertTrue(amoxWarn.contains("Banned Combo"));

        String paraWarn = BannedCombinations.getComboWarningText(rules, "Paracetamol (650mg)");
        assertTrue(paraWarn.contains("Lignocaine"));

        String cleanWarn = BannedCombinations.getComboWarningText(rules, "Cetirizine (10mg)");
        assertEquals("", cleanWarn);
    }

    @Test
    public void pairCheckerDetectsBannedComboAndDuplicateSalt() {
        BannedCombinations.PairResult banned = BannedCombinations.checkPairContradiction(
                rules, "Amoxicillin (500mg)", "Serratiopeptidase (10mg)");
        assertTrue(banned.hasConflict);
        assertTrue(banned.text.contains("**** CONTRADICTION / BANNED COMBINATION DETECTED ****"));
        assertTrue(banned.text.contains("CDSCO BANNED COMBO"));

        BannedCombinations.PairResult dup = BannedCombinations.checkPairContradiction(
                rules, "Paracetamol (650mg)", "Ibuprofen (400mg) + Paracetamol (325mg)");
        assertTrue(dup.hasConflict);
        assertTrue(dup.text.contains("Duplicate Active Ingredient"));

        BannedCombinations.PairResult safe = BannedCombinations.checkPairContradiction(
                rules, "Cetirizine (10mg)", "Pantoprazole (40mg)");
        assertFalse(safe.hasConflict);
        assertTrue(safe.text.contains("No banned combination"));
    }
}
