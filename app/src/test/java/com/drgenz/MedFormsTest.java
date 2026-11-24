package com.drgenz;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class MedFormsTest {
    @Test public void severalFormsAreFoundInTheFixedOrder() {
        Map<String, String> f = MedForms.found(Arrays.asList("Crocin Syrup", "Dolo 650 Tablet", "Paracetamol Injection", "X Drops"));
        assertEquals(Arrays.asList("tabcap", "syrup", "injection", "drops"), new java.util.ArrayList<>(f.keySet()));
        assertEquals("Tablet / Capsule", f.get("tabcap"));
    }

    @Test public void creamOintmentAndGelAreOneChoice() {
        assertEquals(Collections.singletonList("cream"), new java.util.ArrayList<>(MedForms.found(Arrays.asList("A Ointment", "B Gel", "C Cream")).keySet()));
    }

    @Test public void oneFormOrNoFormMeansNothingToAsk() {
        assertTrue(MedForms.found(Arrays.asList("Dolo 650 Tablet", "Calpol 500 Tablet")).size() == 1);
        assertTrue(MedForms.found(Arrays.asList("Mystery Product")).isEmpty());
        assertTrue(MedForms.found(null).isEmpty());
    }

    @Test public void matchesFiltersByForm() {
        assertTrue(MedForms.matches("Dolo 650 Tablet", "tabcap"));
        assertFalse(MedForms.matches("Crocin Syrup", "tabcap"));
        assertTrue(MedForms.matches("Betadine Ointment", "cream"));
        assertTrue(MedForms.matches("Anything", ""));
    }

    /** Illness candidates are {name, group label} (2 elements). Detecting forms must only use the name, never a third element. */
    @Test public void illnessCandidatesWithTwoElementsDoNotThrow() {
        List<String[]> cands = Arrays.asList(new String[]{"Dolo 650 Tablet", "Analgesic"}, new String[]{"Crocin Syrup", ""});
        java.util.ArrayList<String> names = new java.util.ArrayList<>();
        for (String[] c : cands) names.add(c[0]);
        assertEquals(2, MedForms.found(names).size());
    }
}
