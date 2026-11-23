package com.drgenz;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class MedConditionTest {
    private static List<String> p(String s) { return MedCondition.parse(s); }

    @Test public void illnessQuestionsAreRecognised() {
        assertEquals(Arrays.asList("fever"), p("medicines for fever"));
        assertEquals(Arrays.asList("fever"), p("Which medicine is used for fever?"));
        assertEquals(Arrays.asList("headache"), p("what should I take for headache"));
        assertEquals(Arrays.asList("fever", "cough"), p("I have fever and cough"));
        assertEquals(Arrays.asList("headache"), p("I have a severe headache, what medicine can I take"));
        assertEquals(Arrays.asList("diabetes"), p("what is the treatment for diabetes"));
        assertEquals(Arrays.asList("cold"), p("cure for cold"));
        assertEquals(Arrays.asList("acidity"), p("something for acidity"));
        assertEquals(Arrays.asList("fever"), p("fever medicine"));
        assertEquals(Arrays.asList("fever", "cough", "cold"), p("medicines for fever, cough and cold"));
        assertEquals(Arrays.asList("cold and flu"), p("cold and flu medicines"));
        assertEquals(Arrays.asList("sore knee"), p("medicine for sore knee"));   // unknown illness is still an illness question
    }

    @Test public void medicineNamesAreNotIllnessQuestions() {
        for (String s : new String[]{"tell me about paracetamol", "side effects of metformin", "paracetamol", "amoxicillin",
                "dolo 650", "warfarin FDA", "I have a paracetamol tablet", "what is aspirin", "crocin advance tablet", "substitutes of azithral 500"})
            assertEquals(s, Collections.emptyList(), p(s));
    }

    @Test public void useTextIsNormalised() {
        assertArrayEquals(new String[]{"hypertension (high blood pressure)", "hypertension", "high blood pressure"},
                MedCondition.forms("Treatment of Hypertension (high blood pressure)"));
        assertArrayEquals(new String[]{"fever"}, MedCondition.forms("  Fever "));
        assertEquals(0, MedCondition.forms("$name is a combination medicine that relieves ...").length);
    }

    @Test public void wholeWordsOnly() {
        assertTrue(MedCondition.containsWord("hay fever", "fever"));
        assertFalse(MedCondition.containsWord("feverish", "fever"));
        assertFalse(MedCondition.containsWord("hyperfever", "fever"));
    }

    @Test public void exactMatchExcludesRelatedIllnesses() {
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(MedCondition.query("fever")));
        sc.accept("Calpol 500", "Analgesic & Antipyretic-PCM", new String[]{"Treatment of Fever", "Pain relief", "", "", ""});
        sc.accept("Allercet", "H1 Antihistaminics", new String[]{"Treatment of Hay fever", "", "", "", ""});
        String[] out = MedCondition.render(Arrays.asList(MedCondition.query("fever")), sc, null, false, "DISCLAIMER");
        assertTrue(out[0].contains("1 brands list this as a use") || out[0].contains("1 brand"));
        assertTrue(out[0].contains("Calpol 500"));
        assertFalse(out[0].contains("Allercet"));
        assertTrue(out[0].contains("Hay fever"));          // shown only as a related condition
        assertTrue(out[0].contains("DISCLAIMER"));
        assertTrue(out[1].contains("not medical advice"));
    }

    @Test public void goalQuestionsAreRecognised() {
        assertEquals(Arrays.asList("testosterone"), p("how to increase testosterone levels"));
        assertEquals(Arrays.asList("haemoglobin"), p("syrups to increase haemoglobin"));
        assertEquals(Arrays.asList("hemoglobin"), p("medicine to increase hemoglobin"));
        assertEquals(Arrays.asList("haemoglobin"), p("which syrup is good for increasing haemoglobin"));
        assertEquals(Arrays.asList("low haemoglobin"), p("medicines for low haemoglobin"));
        assertEquals(Arrays.asList("immunity"), p("how can I boost my immunity"));
        assertEquals(Arrays.asList("appetite"), p("increase appetite"));
        assertEquals(Arrays.asList("weight"), p("gain weight"));
        assertEquals(Arrays.asList("haemoglobin", "testosterone"), p("increase haemoglobin and testosterone"));
    }

    @Test public void reversedMeaningIsNeverMappedToAnIllness() {
        // "increase sugar" must not become diabetes, "increase blood pressure" must not become hypertension
        assertEquals(Arrays.asList("increase sugar"), p("increase sugar"));
        assertEquals(Arrays.asList("increase blood pressure"), p("how to increase blood pressure"));
        assertEquals(Collections.emptyList(), p("low sugar medicine"));
        for (String c : p("increase sugar")) {
            MedCondition.Query q = MedCondition.query(c);
            assertFalse(q.targets.contains("diabetes"));
            assertFalse(q.targets.contains("type 2 diabetes mellitus"));
        }
    }

    @Test public void dosageFormIsDetected() {
        assertEquals("syrup", MedCondition.parseForm("syrups to increase haemoglobin"));
        assertEquals("syrup", MedCondition.parseForm("fever syrup"));
        assertEquals("tablet", MedCondition.parseForm("iron tablets"));
        assertEquals("injection", MedCondition.parseForm("testosterone injection"));
        assertEquals("", MedCondition.parseForm("medicines for fever"));
        assertEquals(Arrays.asList("fever"), p("fever syrup"));
    }

    @Test public void formFilterKeepsOnlyThatDosageForm() {
        MedCondition.Query q = MedCondition.query("haemoglobin", "syrup");
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(q));
        String[] anemia = {"Treatment of Iron deficiency anemia", "", "", "", ""};
        sc.accept("Anifer Syrup", "Haemopoetic agents", anemia);
        sc.accept("Aftron Tablet", "Haemopoetic agents", anemia);
        sc.accept("Fexid Suspension", "Haemopoetic agents", anemia);
        String[] out = MedCondition.render(Arrays.asList(q), sc, null, false, "D");
        assertTrue(out[0].contains("2 brands list this as a use"));
        assertTrue(out[0].contains("3 in all forms"));
        assertTrue(out[0].contains("Anifer Syrup"));
        assertFalse(out[0].contains("Aftron Tablet"));
        assertTrue(out[0].contains("A blood test is needed"));      // caution for low haemoglobin
    }

    @Test public void shortAnswerShowsOnlyTheFiveMostCommonTypes() {
        MedCondition.Query q = MedCondition.query("fever");
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(q));
        for (int t = 1; t <= 7; t++)
            for (int i = 0; i < 10 - t; i++)          // type 1 has 9 brands, type 7 has 3
                sc.accept("Brand" + t + "x" + i, "Class" + t, new String[]{"Fever", "", "", "", ""});
        String shortText = MedCondition.render(Arrays.asList(q), sc, null, false, "D", false)[0];
        String fullText = MedCondition.render(Arrays.asList(q), sc, null, false, "D", true)[0];
        assertTrue(shortText.contains("Top 5 types, most brands first"));
        assertTrue(shortText.contains("5. Class5"));
        assertFalse(shortText.contains("6. Class6"));
        assertTrue(shortText.contains("Show all types"));
        assertTrue(shortText.indexOf("1. Class1") < shortText.indexOf("2. Class2"));   // most brands first
        assertTrue(fullText.contains("7. Class7"));
        assertFalse(fullText.contains("Show all types"));
    }

    @Test public void energyHeightGlowAreAnsweredOnlyAsNearestRecordedUse() {
        for (String c : new String[]{"energy", "stamina", "height", "glow"}) assertTrue(c, MedCondition.query(c).nearest);
        assertFalse(MedCondition.query("fever").nearest);
        MedCondition.Query q = MedCondition.query("energy");
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(q));
        sc.accept("Multivit Tablet", "Vitamins", new String[]{"Treatment of Nutritional deficiencies", "", "", "", ""});
        String[] out = MedCondition.render(Arrays.asList(q), sc, null, false, "D");
        assertTrue(out[0].contains("No medicine lists \"energy\" itself as a use"));
        assertTrue(out[0].contains("nearest recorded use is Nutritional deficiencies"));
        assertFalse(out[0].contains("brands list this as a use"));
        assertTrue(out[0].contains("please see a doctor if it continues"));
        assertTrue(out[1].contains("The database has no use called energy"));
    }

    @Test public void breastMilkIsNeverGuessed() {
        MedCondition.Query q = MedCondition.query("breast milk");
        assertTrue(q.unsupported);
        assertTrue(q.needles.isEmpty());                       // nothing to scan for
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(q));
        assertFalse(MedCondition.hasResults(sc, null));        // so the app does not ask "syrup, tablet or injection?"
        String[] out = MedCondition.render(Arrays.asList(q), sc, null, false, "D");
        assertTrue(out[0].contains("No medicine is recorded in this database for \"breast milk\""));
        assertTrue(out[0].contains("lactation consultant"));
        assertEquals(Arrays.asList("breast milk"), p("medicine to increase breast milk"));
    }

    @Test public void moreEverydayPhrasings() {
        assertEquals(Arrays.asList("height"), p("how to increase height"));
        assertEquals(Arrays.asList("stamina"), p("medicine to increase stamina"));
        assertEquals(Arrays.asList("tired"), p("I feel tired"));
        assertEquals(Arrays.asList("energy"), p("energy tonic"));
        assertEquals("syrup", MedCondition.parseForm("energy tonic"));
        assertEquals(Collections.emptyList(), p("milk of magnesia"));            // a medicine name, not breast milk
        assertEquals(Collections.emptyList(), p("what strength is dolo"));
    }

    @Test public void formQuestionIsOnlyAskedWhenSomethingWasFound() {
        MedCondition.Query q = MedCondition.query("fever");
        MedCondition.IndianScan empty = new MedCondition.IndianScan(Arrays.asList(q));
        assertFalse(MedCondition.hasResults(empty, null));
        MedCondition.IndianScan found = new MedCondition.IndianScan(Arrays.asList(q));
        found.accept("Dolo 650", "Analgesic", new String[]{"Fever", "", "", "", ""});
        assertTrue(MedCondition.hasResults(found, null));
    }

    private static MedCondition.IndianScan manyTypes(int n) {
        MedCondition.IndianScan sc = new MedCondition.IndianScan(Arrays.asList(MedCondition.query("fever")));
        for (int i = 1; i <= n; i++) {
            for (int k = 0; k < i; k++)                       // type i has i brands, so the order is predictable (most brands first)
                sc.accept("Brand" + i + "x" + k, "ActionClass" + i, new String[]{"Treatment of Fever", "", "", "", ""});
        }
        return sc;
    }

    @Test public void moreTypesAreOfferedInPagesOfFive() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        MedCondition.IndianScan sc = manyTypes(12);
        String first = MedCondition.render(q, sc, null, false, "D")[0];
        assertTrue(first.contains("Top 5 types"));
        List<String[]> more = MedCondition.renderMorePages(q, sc, null, 5, 20, "DISC");
        assertEquals(2, more.size());                          // 12 types: 5 + 5 + 2
        assertTrue(more.get(0)[0].startsWith("MORE MEDICINES FOR: FEVER"));
        assertTrue(more.get(0)[0].endsWith("DISC"));
        assertTrue(more.get(0)[0].contains("6. "));
        assertTrue(more.get(1)[0].contains("11. "));
        assertTrue(more.get(1)[0].contains("12. "));
        assertFalse(more.get(1)[0].contains("13. "));
        assertTrue(more.get(0)[1].startsWith("More types for fever."));
        assertTrue(more.get(0)[1].contains("for example"));
        assertTrue(more.get(0)[1].contains("not medical advice"));
        // the five already shown are not repeated
        for (String[] page : more) assertFalse(page[0].contains("ActionClass12"));
    }

    @Test public void noMorePagesWhenFiveOrFewerTypes() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        assertEquals(0, MedCondition.renderMorePages(q, manyTypes(5), null, 5, 20, "DISC").size());
        assertEquals(0, MedCondition.renderMorePages(q, manyTypes(2), null, 5, 20, "DISC").size());
        assertEquals(0, MedCondition.renderMorePages(q, new MedCondition.IndianScan(q), null, 5, 20, "DISC").size());
    }

    @Test public void morePagesAreCapped() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        assertEquals(3, MedCondition.renderMorePages(q, manyTypes(40), null, 5, 3, "DISC").size());
    }

    @Test public void candidateListTakesOneBrandFromEachTypeBiggestTypeFirst() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        MedCondition.IndianScan sc = manyTypes(6);                   // type i has i brands
        List<String[]> c = MedCondition.candidates(sc, 100);
        assertEquals(21, c.size());                                  // 1+2+...+6 brands in all
        assertTrue(c.get(0)[1].contains("ActionClass6"));            // round 1: the biggest type first ...
        assertTrue(c.get(1)[1].contains("ActionClass5"));
        assertTrue(c.get(5)[1].contains("ActionClass1"));            // ... then every other type once
        assertEquals(10, MedCondition.candidates(sc, 10).size());    // limit
        java.util.Set<String> names = new java.util.HashSet<>();
        for (String[] e : c) assertTrue("duplicate " + e[0], names.add(e[0].toLowerCase()));
    }

    @Test public void candidateListIsEmptyWhenNothingMatches() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        assertEquals(0, MedCondition.candidates(new MedCondition.IndianScan(q), 50).size());
    }

    @Test public void everyMedicineAnswerCarriesTheAdviceSentence() {
        List<MedCondition.Query> q = Arrays.asList(MedCondition.query("fever"));
        MedCondition.IndianScan sc = manyTypes(12);
        assertEquals("All medicines should be taken on the advice of a Registered Medical Practitioner/Physician.", MedCondition.ADVICE);
        assertTrue(MedCondition.render(q, sc, null, false, "D", false)[1].contains(MedCondition.ADVICE));          // first answer, spoken
        assertTrue(MedCondition.render(q, sc, null, false, "D", true)[1].contains(MedCondition.ADVICE));
        for (String[] page : MedCondition.renderMorePages(q, sc, null, 5, 20, "D")) assertTrue(page[1].contains(MedCondition.ADVICE));   // every further page, spoken
    }
}
