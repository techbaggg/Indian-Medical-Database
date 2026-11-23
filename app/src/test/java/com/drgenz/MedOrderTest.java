package com.drgenz;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class MedOrderTest {
    @Test public void tabletsAndCapsulesRankFirst() {
        assertEquals(0, MedOrder.formRank("Dolo 650 Tablet"));
        assertEquals(0, MedOrder.formRank("Pan-D Capsule SR"));
        assertEquals(0, MedOrder.formRank("Paracetamol 500mg TABLETS"));
        assertEquals(0, MedOrder.formRank("Crocin Caplet"));
        assertEquals(0, MedOrder.formRank("Para 500 tab"));
        assertEquals(0, MedOrder.formRank("Amoxyclav 625 cap"));
        assertEquals(0, MedOrder.formRank("TABLET, FILM COATED;ORAL"));                 // FDA form column
        assertEquals(1, MedOrder.formRank("Calpol Oral Suspension"));
        assertEquals(1, MedOrder.formRank("Paracetamol Infusion"));
        assertEquals(1, MedOrder.formRank("Neurobion Injection"));
        assertEquals(1, MedOrder.formRank("Tabcal Syrup"));                              // "tab" inside a word does not count
        assertEquals(1, MedOrder.formRank("Capastat Injection"));
        assertEquals(1, MedOrder.formRank(null));
        assertEquals(1, MedOrder.formRank(""));
    }

    @Test public void sortIsStableAndKeepsTheOrderInsideEachGroup() {
        List<String> in = Arrays.asList("A Oral Suspension", "B Tablet", "C Syrup", "D Capsule", "E Injection", "F Tablet");
        List<String> out = MedOrder.tabletsFirst(in, s -> s);
        assertEquals(Arrays.asList("B Tablet", "D Capsule", "F Tablet", "A Oral Suspension", "C Syrup", "E Injection"), out);
        assertEquals(6, in.size());
        assertEquals("A Oral Suspension", in.get(0));                                    // the input list is not changed
    }
}
