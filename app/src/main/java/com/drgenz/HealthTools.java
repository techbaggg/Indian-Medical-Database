package com.drgenz;

import java.util.Locale;

/**
 * Pure Java offline health calculation helpers (Asian/Indian BMI cutoffs).
 */
public final class HealthTools {
    private HealthTools() { }

    public static final class BmiResult {
        public final double bmi;
        public final String category;
        public final String advice;
        public final double idealMinKg;
        public final double idealMaxKg;

        public BmiResult(double bmi, String category, String advice, double idealMinKg, double idealMaxKg) {
            this.bmi = bmi;
            this.category = category;
            this.advice = advice;
            this.idealMinKg = idealMinKg;
            this.idealMaxKg = idealMaxKg;
        }

        public String summary() {
            return String.format(Locale.ROOT,
                    "BMI: %.1f kg/m² (%s)\nIdeal weight range (Asian/Indian): %.1f – %.1f kg\n%s",
                    bmi, category, idealMinKg, idealMaxKg, advice);
        }
    }

    /**
     * Converts feet + inches to centimeters.
     */
    public static double feetInchesToCm(double feet, double inches) {
        return (feet * 12.0 + inches) * 2.54;
    }

    /**
     * Calculates BMI and classifies using Asian/Indian clinical cutoffs:
     * &lt; 18.5 Underweight, 18.5–22.9 Normal, 23.0–24.9 Overweight, &gt;= 25.0 Obese.
     */
    public static BmiResult calculateAsianBmi(double weightKg, double heightCm) {
        if (weightKg <= 0 || heightCm <= 40) return null;
        double hm = heightCm / 100.0;
        double bmi = weightKg / (hm * hm);
        double minIdeal = 18.5 * hm * hm;
        double maxIdeal = 22.9 * hm * hm;

        String cat;
        String adv;
        if (bmi < 18.5) {
            cat = "Underweight";
            adv = "Discuss balanced protein/calorie nutrition and anemia/thyroid screening with your doctor.";
        } else if (bmi < 23.0) {
            cat = "Normal (Healthy Asian/Indian Range)";
            adv = "Maintain balanced home-cooked meals and 20–30 minutes of daily walking.";
        } else if (bmi < 25.0) {
            cat = "Overweight (Asian/Indian Cutoff ≥ 23.0)";
            adv = "Consider swapping refined carbs for whole millets/dal and a brisk 20-minute post-meal walk.";
        } else {
            cat = "Obese (Asian/Indian Cutoff ≥ 25.0)";
            adv = "Consult a registered physician for BP, fasting sugar/HbA1c, and lipid screening.";
        }
        return new BmiResult(bmi, cat, adv, minIdeal, maxIdeal);
    }
}
