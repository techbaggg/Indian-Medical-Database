package com.drgenz;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class MultilingualVoiceHelperTest {

    @Test
    public void supportedLanguagesIntegrity() {
        assertEquals(19, MultilingualVoiceHelper.SUPPORTED_LANGUAGES.length);
        assertEquals("en-IN", MultilingualVoiceHelper.SUPPORTED_LANGUAGES[0].bcp47Tag);
        assertEquals("Voice: English (India)", MultilingualVoiceHelper.SUPPORTED_LANGUAGES[0].label);

        // All UI labels must strictly remain in English
        for (MultilingualVoiceHelper.LanguageOption opt : MultilingualVoiceHelper.SUPPORTED_LANGUAGES) {
            assertTrue("Label must start with Voice: ", opt.label.startsWith("Voice: "));
            assertTrue("BCP-47 tag must not be empty", opt.bcp47Tag.length() >= 5);
            // Verify all characters in labels are ASCII
            assertTrue("Label must be ASCII English: " + opt.label, MultilingualVoiceHelper.isPureAscii(opt.label));
        }
    }

    @Test
    public void usAndEuropeanSaltMappings() {
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("acetaminophen"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("tylenol"));
        assertEquals("salbutamol", MultilingualVoiceHelper.mapAndClean("albuterol"));
        assertEquals("amoxycillin", MultilingualVoiceHelper.mapAndClean("amoxicillin"));
        assertEquals("amoxycillin", MultilingualVoiceHelper.mapAndClean("amoxicilina"));
        assertEquals("amoxycillin", MultilingualVoiceHelper.mapAndClean("amoxicilline"));
        assertEquals("ibuprofen", MultilingualVoiceHelper.mapAndClean("ibuprofeno"));
        assertEquals("ibuprofen", MultilingualVoiceHelper.mapAndClean("ibuprofene"));
        assertEquals("azithromycin", MultilingualVoiceHelper.mapAndClean("azitromicina"));
        assertEquals("azithromycin", MultilingualVoiceHelper.mapAndClean("azithromycine"));
        assertEquals("omeprazole", MultilingualVoiceHelper.mapAndClean("omeprazol"));
        assertEquals("pantoprazole", MultilingualVoiceHelper.mapAndClean("pantoprazol"));
        assertEquals("metformin", MultilingualVoiceHelper.mapAndClean("metformina"));
        assertEquals("metformin", MultilingualVoiceHelper.mapAndClean("metformine"));
    }

    @Test
    public void indianSpokenSymptomsMapping() {
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("bukhar"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("taap"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("jwaram"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("kaychal"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("jor"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("sar dard"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("sir dard"));
        assertEquals("pantoprazole", MultilingualVoiceHelper.mapAndClean("acidity"));
        assertEquals("pantoprazole", MultilingualVoiceHelper.mapAndClean("gas"));
        assertEquals("cough", MultilingualVoiceHelper.mapAndClean("khansi"));
        assertEquals("cetirizine", MultilingualVoiceHelper.mapAndClean("sardi"));
        assertEquals("metformin", MultilingualVoiceHelper.mapAndClean("sugar"));
        assertEquals("telmisartan", MultilingualVoiceHelper.mapAndClean("bp"));
        assertEquals("dicyclomine", MultilingualVoiceHelper.mapAndClean("pet dard"));
        assertEquals("ondansetron", MultilingualVoiceHelper.mapAndClean("ulti"));
        assertEquals("loperamide", MultilingualVoiceHelper.mapAndClean("dast"));
    }

    @Test
    public void foreignSpokenSymptomsMapping() {
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("fiebre"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("dolor de cabeza"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("fievre"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("fieber"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("kopfschmerzen"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("febre"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("humma"));
        assertEquals("paracetamol", MultilingualVoiceHelper.mapAndClean("temperatura"));
    }

    @Test
    public void tokenByTokenSaltSubstitution() {
        assertEquals("paracetamol 650", MultilingualVoiceHelper.mapAndClean("acetaminophen 650"));
        assertEquals("amoxycillin 500 tablet", MultilingualVoiceHelper.mapAndClean("amoxicillin 500 tablet"));
        assertEquals("salbutamol inhaler", MultilingualVoiceHelper.mapAndClean("albuterol inhaler"));
    }

    @Test
    public void candidateListNormalization() {
        assertEquals("paracetamol", MultilingualVoiceHelper.normalizeSpokenQueryForDb(Arrays.asList("acetaminophen", "tylenol")));
        assertEquals("paracetamol 650", MultilingualVoiceHelper.normalizeSpokenQueryForDb(Collections.singletonList("acetaminophen 650")));
        assertEquals("dolo 650", MultilingualVoiceHelper.normalizeSpokenQueryForDb(Collections.singletonList("Dolo 650")));
    }

    @Test
    public void ttsCardTextSanitization() {
        String raw = "₹ 42.50 for 10 tablets of 650 mg and 5 ml syrup, 100 mcg drops";
        String speech = MultilingualVoiceHelper.formatCardTextForEnglishSpeech(raw);
        assertFalse(speech.contains("₹"));
        assertTrue(speech.contains("Rupees "));
        assertTrue(speech.contains("milligrams"));
        assertTrue(speech.contains("milliliters"));
        assertTrue(speech.contains("micrograms"));
    }
}
