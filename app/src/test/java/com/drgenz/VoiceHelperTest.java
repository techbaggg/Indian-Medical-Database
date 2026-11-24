package com.drgenz;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class VoiceHelperTest {

    @Test
    public void usAndEuropeanSaltMappings() {
        assertEquals("paracetamol", VoiceHelper.mapAndClean("acetaminophen"));
        assertEquals("paracetamol", VoiceHelper.mapAndClean("tylenol"));
        assertEquals("salbutamol", VoiceHelper.mapAndClean("albuterol"));
        assertEquals("amoxycillin", VoiceHelper.mapAndClean("amoxicillin"));
        assertEquals("amoxycillin", VoiceHelper.mapAndClean("amoxicilina"));
        assertEquals("amoxycillin", VoiceHelper.mapAndClean("amoxicilline"));
        assertEquals("ibuprofen", VoiceHelper.mapAndClean("ibuprofeno"));
        assertEquals("ibuprofen", VoiceHelper.mapAndClean("ibuprofene"));
        assertEquals("azithromycin", VoiceHelper.mapAndClean("azitromicina"));
        assertEquals("azithromycin", VoiceHelper.mapAndClean("azithromycine"));
        assertEquals("omeprazole", VoiceHelper.mapAndClean("omeprazol"));
        assertEquals("pantoprazole", VoiceHelper.mapAndClean("pantoprazol"));
        assertEquals("metformin", VoiceHelper.mapAndClean("metformina"));
        assertEquals("metformin", VoiceHelper.mapAndClean("metformine"));
    }

    @Test
    public void englishSpokenSymptomsMapping() {
        assertEquals("fever", VoiceHelper.mapAndClean("fever"));
        assertEquals("paracetamol", VoiceHelper.mapAndClean("bukhar"));
        assertEquals("paracetamol", VoiceHelper.mapAndClean("sar dard"));
        assertEquals("paracetamol", VoiceHelper.mapAndClean("headache"));
        assertEquals("pantoprazole", VoiceHelper.mapAndClean("acidity"));
        assertEquals("pantoprazole", VoiceHelper.mapAndClean("gas"));
        assertEquals("cough", VoiceHelper.mapAndClean("khansi"));
        assertEquals("cough", VoiceHelper.mapAndClean("cough"));
        assertEquals("cetirizine", VoiceHelper.mapAndClean("cold"));
        assertEquals("metformin", VoiceHelper.mapAndClean("sugar"));
        assertEquals("metformin", VoiceHelper.mapAndClean("diabetes"));
        assertEquals("telmisartan", VoiceHelper.mapAndClean("bp"));
        assertEquals("telmisartan", VoiceHelper.mapAndClean("blood pressure"));
        assertEquals("dicyclomine", VoiceHelper.mapAndClean("stomach pain"));
        assertEquals("ondansetron", VoiceHelper.mapAndClean("vomiting"));
        assertEquals("loperamide", VoiceHelper.mapAndClean("loose motion"));
    }

    @Test
    public void tokenByTokenSaltSubstitution() {
        assertEquals("paracetamol 650", VoiceHelper.mapAndClean("acetaminophen 650"));
        assertEquals("amoxycillin 500 tablet", VoiceHelper.mapAndClean("amoxicillin 500 tablet"));
        assertEquals("salbutamol inhaler", VoiceHelper.mapAndClean("albuterol inhaler"));
    }

    @Test
    public void candidateListNormalization() {
        assertEquals("paracetamol", VoiceHelper.normalizeSpokenQueryForDb(Arrays.asList("acetaminophen", "tylenol")));
        assertEquals("paracetamol 650", VoiceHelper.normalizeSpokenQueryForDb(Collections.singletonList("acetaminophen 650")));
        assertEquals("dolo 650", VoiceHelper.normalizeSpokenQueryForDb(Collections.singletonList("Dolo 650")));
    }

    @Test
    public void ttsCardTextSanitization() {
        String raw = "₹ 42.50 for 10 tablets of 650 mg and 5 ml syrup, 100 mcg drops";
        String speech = VoiceHelper.formatCardTextForEnglishSpeech(raw);
        assertFalse(speech.contains("₹"));
        assertTrue(speech.contains("Rupees "));
        assertTrue(speech.contains("milligrams"));
        assertTrue(speech.contains("milliliters"));
        assertTrue(speech.contains("micrograms"));
    }
}
