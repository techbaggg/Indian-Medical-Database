package com.drgenz;

import static org.junit.Assert.*;

import org.junit.Test;

public class HealthToolsTest {

    @Test
    public void asianBmiCutoffsMatchIndianGuidelines() {
        // 170 cm -> 1.7m -> m^2 = 2.89
        HealthTools.BmiResult normal = HealthTools.calculateAsianBmi(62.0, 170.0);
        assertNotNull(normal);
        assertEquals(21.45, normal.bmi, 0.1);
        assertTrue(normal.category.startsWith("Normal"));

        HealthTools.BmiResult overweight = HealthTools.calculateAsianBmi(69.0, 170.0); // 23.87
        assertNotNull(overweight);
        assertTrue(overweight.category.startsWith("Overweight"));

        HealthTools.BmiResult obese = HealthTools.calculateAsianBmi(75.0, 170.0); // 25.95
        assertNotNull(obese);
        assertTrue(obese.category.startsWith("Obese"));

        HealthTools.BmiResult under = HealthTools.calculateAsianBmi(50.0, 170.0); // 17.30
        assertNotNull(under);
        assertTrue(under.category.startsWith("Underweight"));
    }

    @Test
    public void feetInchesConversionAndInvalidInputs() {
        assertEquals(170.18, HealthTools.feetInchesToCm(5, 7), 0.1);
        assertNull(HealthTools.calculateAsianBmi(0, 170));
        assertNull(HealthTools.calculateAsianBmi(65, 20));
    }
}
