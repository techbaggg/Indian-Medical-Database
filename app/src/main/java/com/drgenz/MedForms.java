package com.drgenz;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which dosage forms (tablet / syrup / injection ...) a set of medicine names comes in, so BOTH screens can ask
 * "Which form would you like?" the same way. The form is read from the product name ("Dolo 650 Tablet", "Crocin Syrup").
 * Pure Java (no Android classes) so it can be unit-tested on a computer.
 */
public final class MedForms {
    private MedForms() { }

    /** Form key -> label shown on the button. The keys are the ones MedCondition.parseForm and PriceLogic.formMatches use. */
    public static final Map<String, String> LABELS = new LinkedHashMap<>();
    static {
        LABELS.put("tabcap", "Tablet / Capsule");
        LABELS.put("syrup", "Syrup / Suspension");
        LABELS.put("injection", "Injection");
        LABELS.put("drops", "Drops");
        LABELS.put("cream", "Cream / Ointment / Gel");
    }

    private static PriceItem probe(String name) { return new PriceItem(name == null ? "" : name, 0, "", false, "", ""); }

    /** Does this product name belong to this form key? ("cream" also covers ointment and gel.) */
    public static boolean matches(String name, String formKey) {
        PriceItem p = probe(name);
        if (formKey == null || formKey.isEmpty()) return true;
        if (formKey.equals("cream")) return PriceLogic.formMatches(p, "cream") || PriceLogic.formMatches(p, "ointment") || PriceLogic.formMatches(p, "gel");
        return PriceLogic.formMatches(p, formKey);
    }

    /** The forms present among these names (in the fixed order of LABELS), each with its label. Never null. */
    public static Map<String, String> found(Iterable<String> names) {
        Map<String, String> out = new LinkedHashMap<>();
        if (names == null) return out;
        List<String> all = new ArrayList<>();
        for (String n : names) all.add(n);
        for (Map.Entry<String, String> e : LABELS.entrySet())
            for (String n : all) if (matches(n, e.getKey())) { out.put(e.getKey(), e.getValue()); break; }
        return out;
    }
}
