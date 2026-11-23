package com.drgenz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Which medicines are listed for fever / cough / diabetes ...?" – reference lookup by illness.
 *
 * Pure Java (no Android classes) so it can be unit-tested. It never recommends a medicine to a person: it reports which
 * products the bundled database lists under a condition, grouped by pharmacological class, and always adds the
 * "reference only, ask a doctor or pharmacist" notice.
 *
 * Indian database: matches the "use0..use4" fields. A medicine is listed only when the condition is one of its uses
 * (so "fever" does not return hay fever or typhoid fever products; those are shown as related conditions).
 * European database: matches the therapeutic area of centrally authorised EMA products.
 * FDA Drugs@FDA catalogue has no complete condition-to-medicine mapping; product-specific indications are available separately in FDA Drug Labels.
 */
public final class MedCondition {
    private MedCondition() { }

    // =====================================================================================================
    // 1. Understanding the question
    // =====================================================================================================

    /** What people say -> the wording the databases use. Keys are separated by '|'. */
    private static final Map<String, String[]> ALIAS = new LinkedHashMap<>();
    private static void a(String keys, String... targets) { for (String k : keys.split("\\|")) ALIAS.put(k.trim(), targets); }
    /** Like a(), plus a note shown with the answer (used when the match is only the nearest recorded use). */
    private static final Map<String, String> KEY_NOTES = new HashMap<>();
    private static void an(String keys, String note, String... targets) { a(keys, targets); for (String k : keys.split("\\|")) KEY_NOTES.put(k.trim(), note); }
    /** Topics for which the database records nothing useful. They are answered with an explanation, never with a guess. */
    private static final Map<String, String> UNSUPPORTED = new HashMap<>();
    private static void none(String keys, String note) { for (String k : keys.split("\\|")) { ALIAS.put(k.trim(), new String[0]); UNSUPPORTED.put(k.trim(), note); } }
    static {
        a("fever|high fever|temperature|high temperature|pyrexia|body temperature|viral fever", "fever");
        a("headache|head ache|head pain", "headache");
        a("migraine", "migraine");
        a("cold|common cold", "common cold");
        a("flu|influenza|cold and flu", "common cold", "influenza", "flu");
        a("runny nose|running nose|sneezing|blocked nose|stuffy nose|nose block|nasal congestion|congestion",
                "sneezing and runny nose due to allergies", "nasal congestion", "blocked nose", "runny nose", "sneezing");
        a("cough|dry cough|wet cough|productive cough|cough with phlegm|phlegm", "cough", "dry cough", "cough with mucus");
        a("sore throat|throat pain|throat infection", "sore throat", "throat infection");
        a("pain|body pain|body ache|bodyache|aches|general pain|painkiller|pain killer|analgesic", "pain relief", "pain");
        a("muscle pain|muscle ache|muscular pain|muscle spasm|sprain", "muscular pain", "pain due to muscle spasm", "muscle pain");
        a("back pain|backache|neck pain", "back pain", "neck pain", "muscular pain", "pain due to muscle spasm");
        a("joint pain|knee pain", "joint pain");
        a("nerve pain|neuropathic pain|neuralgia", "neuropathic pain");
        a("tooth ache|toothache|dental pain", "toothache", "dental pain");
        a("period pain|menstrual pain|menstrual cramps|periods pain", "menstrual pain");
        a("stomach pain|stomach ache|stomachache|abdominal pain|tummy pain|belly pain|stomach cramps", "abdominal pain", "abdominal cramp");
        a("acidity|acid reflux|reflux|gerd|heartburn|gastric|gastritis|gas trouble|indigestion|dyspepsia",
                "acidity", "heartburn", "gastroesophageal reflux disease", "acid reflux", "indigestion", "functional dyspepsia");
        a("gas|bloating|flatulence", "bloating", "flatulence", "gas");
        a("ulcer|stomach ulcer|peptic ulcer", "peptic ulcer disease", "stomach ulcers");
        a("vomiting|vomit|vomitting|nausea|motion sickness|travel sickness", "vomiting", "nausea", "motion sickness");
        a("diarrhoea|diarrhea|loose motion|loose motions|loose stools|loose stool|dysentery", "diarrhea", "dysentery");
        a("constipation|hard stools", "constipation");
        a("allergy|allergies|allergic|allergic reaction|urticaria|hives", "allergic conditions", "allergic skin conditions",
                "sneezing and runny nose due to allergies", "severe allergic reactions");
        a("hay fever", "hay fever");
        a("itching|itchy skin|skin allergy|rash", "skin conditions with inflammation and itching", "allergic skin conditions", "itching");
        a("diabetes|sugar|blood sugar|high sugar|diabetic|sugar disease", "type 2 diabetes mellitus", "diabetes");
        a("blood pressure|bp|high bp|hypertension|high blood pressure", "hypertension", "high blood pressure");
        a("low blood pressure|low bp|hypotension", "low blood pressure", "hypotension");
        a("cholesterol|high cholesterol", "high cholesterol");
        a("heart attack", "heart attack");
        a("heart failure", "heart failure");
        a("chest pain|angina", "angina", "chest pain");
        a("stroke", "stroke");
        a("infection|infections|bacterial infection|antibiotic|antibiotics", "bacterial infections");
        a("skin infection|skin infections", "skin infections", "bacterial skin infections", "fungal skin infections");
        a("fungal infection|fungus|ringworm|fungal", "fungal infections", "fungal skin infections", "ringworm");
        a("worms|worm|worm infection|deworming|intestinal worms", "worm infections", "intestinal worms");
        a("malaria", "malaria");
        a("typhoid|typhoid fever", "typhoid fever");
        a("tuberculosis|tb", "tuberculosis", "tuberculosis (tb)");
        a("asthma", "asthma");
        a("copd", "chronic obstructive pulmonary disease");
        a("depression|low mood", "depression");
        a("anxiety|tension|nervousness", "anxiety", "anxiety disorder");
        a("insomnia|sleeplessness|sleep problem|cannot sleep|sleep", "insomnia");
        a("epilepsy|fits|seizures|seizure", "epilepsy/seizures", "epilepsy", "seizures");
        a("thyroid|hypothyroidism", "hypothyroidism", "thyroid");
        a("uti|urine infection|urinary infection|urinary tract infection", "urinary tract infection", "urinary tract infections");
        a("piles|haemorrhoids|hemorrhoids", "piles", "hemorrhoids", "haemorrhoids");
        a("acne|pimples", "acne");
        a("hair loss|hair fall|hair growth|baldness|hair regrowth", "hair loss");
        a("eczema", "eczema");
        a("psoriasis", "psoriasis");
        a("scabies", "scabies");
        a("arthritis", "osteoarthritis", "rheumatoid arthritis", "arthritis");
        a("gout", "gout");
        a("weakness|vitamin deficiency|vitamin|vitamins|nutrition", "nutritional deficiencies", "vitamin b12 deficiency");
        a("morning sickness|pregnancy nausea", "nausea and vomiting in pregnancy");
        a("eye infection|conjunctivitis|red eye", "bacterial eye infections", "conjunctivitis");
        a("dry eyes|dry eye", "dry eyes");
        a("dizziness|vertigo", "vertigo");
        a("erectile dysfunction", "erectile dysfunction");
        a("cancer", "cancer");
        // --- goals: "increase haemoglobin", "boost appetite" ... mapped to the database's own wording ---
        a("haemoglobin|hemoglobin|hb|low hemoglobin|low haemoglobin|hemoglobin level|haemoglobin level|blood count|low blood count|red blood cells|rbc|iron|iron deficiency|blood tonic|anaemia|anemia|anaemic|anemic",
                "iron deficiency anemia", "iron deficiency anaemia", "anemia", "anaemia");
        a("testosterone|low testosterone|testosterone level|male hormone|hypogonadism|male hypogonadism|low t|androgen|androgens", "male hypogonadism", "hypogonadism");
        a("libido|sex drive|sexual weakness|sexual performance|erectile dysfunction|impotence", "erectile dysfunction");
        a("sperm|sperm count|male fertility|male infertility", "male infertility");
        a("fertility|infertility|conceive|get pregnant|ovulation|female infertility", "female infertility", "infertility due to anovulation", "infertility");
        a("appetite|loss of appetite|low appetite|weight gain|gain weight|weight|underweight|hunger", "appetite stimulant");
        a("weight loss|lose weight|obesity|overweight", "obesity");
        a("memory|memory loss|brain tonic|brain|forgetfulness|concentration", "age related memory loss");
        a("immunity|immune system|immunity booster|immune", "immunity booster in viral infections");
        a("calcium|calcium deficiency", "calcium deficiency");
        a("vitamin d|vitamin d deficiency", "vitamin d deficiency");
        a("vitamin b12|b12|b12 deficiency|vitamin b 12", "vitamin b12 deficiency");
        a("bone|bones|bone strength|bone density|weak bones|osteoporosis", "osteoporosis", "post menopausal osteoporosis");
        // --- topics where the database has no use of that name: nearest recorded use, clearly labelled ---
        an("energy|stamina|tiredness|tired|fatigue|low energy|energy boost|vitality|body strength",
                "Tiredness has many causes, so please see a doctor if it continues.",
                "nutritional deficiencies");
        an("height|grow taller|taller|height growth|short stature|growth hormone",
                "These are prescription growth-hormone injections, diagnosed and supervised by a doctor. No medicine is recorded for increasing height in general.",
                "growth failure due to growth hormone deficiency");
        an("glow|glowing skin|skin glow|fair skin|fairness|skin whitening|skin lightening|skin brightening|skin tone|dark spots|dark patches|pigmentation|melasma",
                "These are medical skin conditions (melasma and hyperpigmentation): please ask a doctor or dermatologist, and do not use a product only to change skin colour.",
                "melasma", "hyperpigmentation");
        none("breast milk|milk supply|lactation|breastfeeding|more milk|mother milk",
                "The database has no medicine recorded for increasing breast milk. Its only related entry, \"high levels of prolactin\", is a different condition that needs a doctor. "
                + "For low milk supply please ask a doctor, midwife or lactation consultant.");
    }

    /** Words that may follow "increase / boost / low". Anything else (for example "sugar" or "blood pressure") is NOT turned
     *  into an illness, because "increase sugar" must never return diabetes medicines (the opposite meaning). */
    private static final Set<String> GOALS = new HashSet<>(java.util.Arrays.asList(
            "haemoglobin", "hemoglobin", "hb", "iron", "red blood cells", "rbc", "blood count", "testosterone", "male hormone",
            "libido", "sex drive", "sperm count", "sperm", "fertility", "appetite", "weight", "memory", "brain", "concentration",
            "immunity", "immune system", "calcium", "vitamin d", "vitamin b12", "b12", "bone density", "bone strength", "bones", "hair growth",
            "energy", "stamina", "height", "glow", "skin glow", "skin tone", "fairness", "fair skin", "breast milk", "milk supply", "lactation", "vitality"));

    static boolean isGoal(String t) { return GOALS.contains(t) || GOALS.contains(singular(t)); }

    private static final String VERBS = "(?:medicines?|medications?|medicin|tablets?|drugs?|syrups?|tonics?|injections?|drops|gels?|lotions?|sprays?|powders?|sachets?|solutions?|liquids?|suspensions?|capsules?|pills?|remed(?:y|ies)|treatments?|therapy|ointments?|creams?)";
    private static final Pattern P_FOR = Pattern.compile("\\b(?:" + VERBS + "|something|anything)"
            + "\\b.*?\\b(?:for|to treat|to cure|to relieve|to control|against|used for|used in|used to treat|in case of|during)\\s+(.+)$");
    private static final Pattern P_WHATTAKE = Pattern.compile("\\b(?:what|which|something)\\s+(?:can|should|do|to|would|may)?\\s*(?:i|we|you)?\\s*(?:take|use|give|have|eat|drink)\\s+(?:for|in|during|when)\\s+(.+)$");
    private static final Pattern P_TREAT = Pattern.compile("\\b(?:treat|treating|treatment of|treatment for|cure|curing|relieve|relieving|relief from|relief for|remedy for|remedies for|help with|helps with|good for)\\s+(?:for\\s+|of\\s+|from\\s+)?(.+)$");
    private static final Pattern P_INCREASE = Pattern.compile("\\b(?:increase|increasing|boost|boosting|raise|raising|improve|improving|enhance|enhancing|gain|gaining|build|building|get more|restore|restoring|correct|correcting)\\s+(?:my\\s+|the\\s+|your\\s+|our\\s+|body\\s+)?(.+)$");
    private static final Pattern P_IHAVE = Pattern.compile("\\b(?:i have|i has|i feel|i am feeling|i am|im feeling|im|feeling|i am having|i am suffering from|i suffer from|i got|i am down with|i am having|my (?:child|son|daughter|wife|husband|mother|father) has|patient has|patient with|suffering from|having)\\s+(.+)$");
    private static final Pattern P_SUFFIX = Pattern.compile("^(.+?)\\s+" + VERBS + "$");
    private static final Pattern CUT_TAIL = Pattern.compile("\\s+(?:what|which|please|tell|give|suggest|recommend|any|can|should|could|help|how|and what|so what|what medicine|medicine|medicines|tablet|tablets|drug|drugs|treatment|now)\\b.*$");
    private static final Pattern LEAD = Pattern.compile("^(?:(?:hey|ok|okay|please|kindly|can you|could you|would you|will you|tell me|show me|give me|suggest|recommend|list|find|search|i want|i need|i would like|let me know|do you know|how to|how can i|how do i|how can we|how should i|how could i|ways to|best way to|what is the best way to|what are the ways to|what are the|what is the|what are|what is|which are the|which are)\\s+)+");
    private static final Pattern ADJ = Pattern.compile("^(?:mild|severe|bad|slight|persistent|chronic|continuous|terrible|acute|little|small|very|really|sudden|constant|frequent)\\s+");
    private static final Pattern ART = Pattern.compile("^(?:a|an|the|my|some|any|this|that|his|her|our|their|your)\\s+");
    private static final Pattern TAILWORDS = Pattern.compile("\\s+(?:problem|problems|issue|issues|symptom|symptoms|please|thanks|thank you|now|today|currently|levels|level|count|naturally|quickly|fast|in body|in the body|in my body|in blood|in the blood|at home)$");
    private static final Pattern SPLIT = Pattern.compile("\\s*(?:,|\\band\\b|\\bor\\b|\\bwith\\b|\\bplus\\b|\\balong with\\b|\\bas well as\\b|\\balso\\b)\\s*");

    /** Lower-case, no punctuation or apostrophes, single spaces. */
    static String clean(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT).replace("\u2019", "").replace("'", "");
        s = s.replaceAll("[^a-z0-9/ ,&-]", " ").replaceAll("\\s+", " ").trim();
        return s;
    }

    /**
     * @return the illness(es) the person asked about, or an empty list when this is not an illness question
     * (for example a plain medicine name such as "paracetamol", which is handled by the normal name search).
     */
    public static List<String> parse(String spoken) {
        String s = clean(spoken);
        s = LEAD.matcher(s).replaceFirst("").trim();
        if (s.isEmpty()) return new ArrayList<>();
        String cond = null; boolean strong = true;
        Matcher m;
        if ((m = P_FOR.matcher(s)).find()) cond = m.group(1);
        else if ((m = P_WHATTAKE.matcher(s)).find()) cond = m.group(1);
        else if ((m = P_TREAT.matcher(s)).find()) cond = m.group(1);
        else if ((m = P_INCREASE.matcher(s)).find()) return goalConditions(m.group(1));
        else if ((m = P_IHAVE.matcher(s)).find()) { cond = m.group(1); strong = false; }
        else if ((m = P_SUFFIX.matcher(s)).find()) { cond = m.group(1); strong = false; }
        else { cond = s; strong = false; }       // the whole sentence is just an illness word, e.g. "fever"
        cond = CUT_TAIL.matcher(" " + cond).replaceFirst("").trim();

        List<String> out = new ArrayList<>();
        for (String part : splitConditions(cond)) {
            String c = normalizeCondition(part);
            if (c.isEmpty()) continue;
            // Weak patterns (I have..., "X medicine", a bare word) only count when the word really is an illness we know.
            if (!strong && !isKnown(c)) continue;
            if (!out.contains(c)) out.add(c);
            if (out.size() == 3) break;
        }
        // "I have X" with an unknown word is not an illness question; strong patterns with unknown words are (user asked "medicine for X").
        return out;
    }

    /** "increase haemoglobin and testosterone": goal words are mapped; anything else becomes an unknown "increase X" (never an illness). */
    private static List<String> goalConditions(String raw) {
        String c = CUT_TAIL.matcher(" " + raw).replaceFirst("").trim();
        List<String> out = new ArrayList<>();
        for (String part : SPLIT.split(c)) {
            String x = normalizeGoalWord(part);
            if (x.isEmpty()) continue;
            String item = isGoal(x) ? x : "increase " + x;
            if (!out.contains(item)) out.add(item);
            if (out.size() == 3) break;
        }
        return out;
    }

    private static String normalizeGoalWord(String raw) {
        String x = clean(raw);
        x = ART.matcher(x).replaceFirst("").trim();
        for (int i = 0; i < 2; i++) x = TAILWORDS.matcher(x).replaceFirst("").trim();
        return x;
    }

    /** Dosage-form words in the question ("syrups to increase haemoglobin", "iron tablets") -> a form key, or "" when none. */
    private static final String[][] FORMS = {
            {"syrup", "syrup", "syrups", "tonic", "tonics", "liquid", "liquids", "suspension", "suspensions"},
            {"tablet", "tablet", "tablets", "pill", "pills"},
            {"capsule", "capsule", "capsules"},
            {"injection", "injection", "injections", "injectable"},
            {"drops", "drop", "drops"},
            {"cream", "cream", "creams"},
            {"ointment", "ointment", "ointments"},
            {"gel", "gel", "gels"},
            {"lotion", "lotion", "lotions"},
            {"spray", "spray", "sprays"},
            {"powder", "powder", "powders", "sachet", "sachets"},
            {"solution", "solution", "solutions"},
    };
    private static final Map<String, String[]> FORM_NEEDLES = new HashMap<>();
    static {
        FORM_NEEDLES.put("syrup", new String[]{"syrup", "suspension", "tonic", "elixir", "oral solution", "oral liquid"});
        FORM_NEEDLES.put("tablet", new String[]{"tablet"});
        FORM_NEEDLES.put("tabcap", new String[]{"tablet", "capsule", "caplet"});      // the "Tablet / Capsule" button
        FORM_NEEDLES.put("capsule", new String[]{"capsule"});
        FORM_NEEDLES.put("injection", new String[]{"injection"});
        FORM_NEEDLES.put("drops", new String[]{"drops", "drop"});
        FORM_NEEDLES.put("cream", new String[]{"cream"});
        FORM_NEEDLES.put("ointment", new String[]{"ointment"});
        FORM_NEEDLES.put("gel", new String[]{"gel"});
        FORM_NEEDLES.put("lotion", new String[]{"lotion"});
        FORM_NEEDLES.put("spray", new String[]{"spray"});
        FORM_NEEDLES.put("powder", new String[]{"powder", "sachet"});
        FORM_NEEDLES.put("solution", new String[]{"solution"});
    }

    public static String parseForm(String spoken) {
        String s = " " + clean(spoken) + " ";
        for (String[] f : FORMS) for (int i = 1; i < f.length; i++) if (s.contains(" " + f[i] + " ")) return f[0];
        return "";
    }

    private static List<String> splitConditions(String cond) {
        String whole = normalizeCondition(cond);
        List<String> parts = new ArrayList<>();
        if (ALIAS.containsKey(whole)) { parts.add(whole); return parts; }   // e.g. "cold and flu" is one known term
        for (String p : SPLIT.split(cond)) if (!p.trim().isEmpty()) parts.add(p.trim());
        return parts;
    }

    static String normalizeCondition(String raw) {
        String c = clean(raw);
        c = ART.matcher(c).replaceFirst("").trim();
        if (!ALIAS.containsKey(c)) {
            Matcher gm = Pattern.compile("^(?:low|lower|decreased|reduced|less|increase|increasing|boost|boosting|raise|raising|improve|improving|more)\\s+(.+)$").matcher(c);
            if (gm.find()) {
                String rest = normalizeGoalWord(gm.group(1));
                if (isGoal(rest)) return rest;        // "low haemoglobin", "increasing appetite" -> the goal word
                return c;                             // anything else stays as typed (never mapped to an illness)
            }
            String t = TAILWORDS.matcher(c).replaceFirst("").trim();
            String u = ADJ.matcher(t).replaceFirst("").trim();
            u = ART.matcher(u).replaceFirst("").trim();
            if (ALIAS.containsKey(t)) c = t; else if (ALIAS.containsKey(u)) c = u; else c = u;
        }
        return c;
    }

    /** For tests: every everyday word the question parser understands. */
    static Set<String> aliasKeys() { return ALIAS.keySet(); }

    private static boolean isKnown(String c) { return ALIAS.containsKey(c) || ALIAS.containsKey(singular(c)); }

    static String singular(String t) {
        if (t.endsWith("ies") && t.length() > 4) return t.substring(0, t.length() - 3) + "y";
        if (t.endsWith("s") && !t.endsWith("ss") && !t.endsWith("is") && !t.endsWith("us") && t.length() > 3) return t.substring(0, t.length() - 1);
        return t;
    }

    // =====================================================================================================
    // 2. A compiled question
    // =====================================================================================================

    public static final class Query {
        public final String label;          // what the person said, for display
        final Set<String> targets;          // normalized phrases that count as an exact match
        final List<String> related;         // single words / phrases that mark a RELATED condition
        public final List<String> needles;  // lower-case ASCII strings that must appear in a raw row to be worth parsing
        public final String form;           // "syrup", "tablet" ... or "" for any form
        final String[] formNeedles;         // words that must appear in the brand name when a form was asked for
        public final String note;           // extra caution shown for hormone / blood questions, or ""
        public final boolean unsupported;   // the database records nothing for this topic (for example breast milk)
        public final boolean nearest;       // only the nearest recorded use is shown (energy, height, glow)

        Query(String label, Set<String> targets, List<String> related, List<String> needles, String form, String note, boolean unsupported, boolean nearest) {
            this.label = label; this.targets = targets; this.related = related; this.needles = needles;
            this.form = form == null ? "" : form;
            this.formNeedles = this.form.isEmpty() ? new String[0] : FORM_NEEDLES.getOrDefault(this.form, new String[0]);
            this.note = note == null ? "" : note;
            this.unsupported = unsupported;
            this.nearest = nearest;
        }
    }

    public static Query query(String condition) { return query(condition, ""); }

    public static Query query(String condition, String form) {
        String c = normalizeCondition(condition);
        String[] t = ALIAS.get(c);
        String key = c;
        if (t == null) { t = ALIAS.get(singular(c)); key = singular(c); }
        if (UNSUPPORTED.containsKey(key))                      // nothing recorded: no scan, just the explanation
            return new Query(capitalize(c), new LinkedHashSet<String>(), new ArrayList<String>(), new ArrayList<String>(), form, UNSUPPORTED.get(key), true, false);
        LinkedHashSet<String> targets = new LinkedHashSet<>();
        if (t != null) for (String x : t) targets.add(clean(x));
        targets.add(c); targets.add(singular(c));
        targets.remove("");
        LinkedHashSet<String> rel = new LinkedHashSet<>();
        rel.add(c); rel.add(singular(c));
        if (t != null && t.length > 0) rel.add(clean(t[0]));
        rel.remove("");
        LinkedHashSet<String> needles = new LinkedHashSet<>();
        for (String x : targets) needles.add(x.replace("&", "").trim().split("/")[0].trim());
        for (String x : rel) needles.add(x.split("/")[0].trim());
        List<String> nl = new ArrayList<>();
        for (String n : needles) if (n.length() >= 2) nl.add(n);
        String note = "";
        if (targets.contains("male hypogonadism"))
            note = "Testosterone and other hormone medicines are prescription-only. They need blood tests and a doctor's supervision, and must not be used for muscle building or performance.";
        else if (targets.contains("iron deficiency anemia"))
            note = "A blood test is needed to find the cause of low haemoglobin, and iron is not right for every kind of anaemia, so a doctor should decide.";
        if (KEY_NOTES.containsKey(key)) note = KEY_NOTES.get(key);
        return new Query(capitalize(c), targets, new ArrayList<>(rel), nl, form, note, false, KEY_NOTES.containsKey(key));
    }

    // =====================================================================================================
    // 3. Indian database: one pass over all rows
    // =====================================================================================================

    private static final Pattern PFX = Pattern.compile("^(?:treatment|prevention|management|relief|control|prophylaxis|symptomatic relief|short[- ]term treatment|long[- ]term treatment)(?: and (?:treatment|prevention|management|control))?\\s+(?:of|for)\\s+", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAREN = Pattern.compile("\\(([^)]*)\\)");
    private static final String[] NONE = new String[0];

    /** The comparable spellings of one "use" text: full phrase, phrase without brackets, text inside brackets. */
    static String[] forms(String raw) {
        if (raw == null) return NONE;
        String u = raw.trim();
        if (u.isEmpty() || u.length() > 90 || u.indexOf('$') >= 0) return NONE;   // long marketing text, not a condition
        u = PFX.matcher(u).replaceFirst("").trim().toLowerCase(Locale.ROOT).replace("\u2019", "").replace("'", "").replace("&", "and");
        u = u.replaceAll("\\s+", " ");
        if (u.isEmpty()) return NONE;
        String noParen = u.replaceAll("\\s*\\([^)]*\\)", "").trim();
        Matcher m = PAREN.matcher(u);
        String inside = m.find() ? m.group(1).trim() : "";
        LinkedHashSet<String> f = new LinkedHashSet<>();
        f.add(u); if (!noParen.isEmpty()) f.add(noParen); if (!inside.isEmpty()) f.add(inside);
        return f.toArray(new String[0]);
    }

    static boolean containsWord(String hay, String term) {
        if (term.isEmpty()) return false;
        int from = 0;
        while (true) {
            int i = hay.indexOf(term, from);
            if (i < 0) return false;
            boolean left = i == 0 || !Character.isLetterOrDigit(hay.charAt(i - 1));
            int e = i + term.length();
            boolean right = e >= hay.length() || !Character.isLetterOrDigit(hay.charAt(e));
            if (left && right) return true;
            from = i + 1;
        }
    }

    static final int CANDS = 40;

    static final class Group {
        final String label; int count; final List<String> samples = new ArrayList<>(3); int seen;
        final List<String> cands = new ArrayList<>();      // up to CANDS brand names of this type, for the list of medicines
        Group(String l) { label = l; }
    }

    static final class QueryResult {
        final Query q; int total; int totalAll; final Map<String, Group> groups = new LinkedHashMap<>();
        final Map<String, Integer> related = new HashMap<>();
        final Map<String, Integer> matched = new HashMap<>();   // the database's own wording that was matched
        QueryResult(Query q) { this.q = q; }
    }

    /** Collects the answer for several illnesses in a single pass over the catalogue. */
    public static final class IndianScan {
        private final List<QueryResult> results = new ArrayList<>();
        private final Random rnd = new Random(42);   // fixed seed: the same question always shows the same example brands
        private final Random rndC = new Random(7);   // separate stream for the candidate list, so the examples above never change

        public IndianScan(List<Query> queries) { for (Query q : queries) results.add(new QueryResult(q)); }

        /** Strings to look for (lower-case) before a row is parsed; keeps the scan fast. */
        public List<String> needles() {
            LinkedHashSet<String> all = new LinkedHashSet<>();
            for (QueryResult r : results) all.addAll(r.q.needles);
            return new ArrayList<>(all);
        }

        public void accept(String name, String action, String[] uses) {
            String[][] uf = new String[uses.length][];
            for (int i = 0; i < uses.length; i++) uf[i] = forms(uses[i]);
            String lname = name == null ? "" : name.toLowerCase(Locale.ROOT);
            for (QueryResult r : results) {
                boolean exact = false;
                Set<String> relatedHere = null, matchedHere = null;
                for (String[] fs : uf) {
                    if (fs.length == 0) continue;
                    boolean thisExact = false;
                    for (String f : fs) if (r.q.targets.contains(f)) { thisExact = true; break; }
                    if (thisExact) { exact = true; if (matchedHere == null) matchedHere = new HashSet<>(); matchedHere.add(fs[0]); continue; }
                    for (String term : r.q.related) {
                        boolean hit = false;
                        for (String f : fs) if (containsWord(f, term)) { hit = true; break; }
                        if (hit) { if (relatedHere == null) relatedHere = new HashSet<>(); relatedHere.add(fs[0]); break; }
                    }
                }
                if (exact) r.totalAll++;
                if (r.q.formNeedles.length > 0) {      // "syrups for ...": keep only brands whose name contains the form word
                    boolean has = false;
                    for (String fnd : r.q.formNeedles) if (lname.contains(fnd)) { has = true; break; }
                    if (!has) continue;
                }
                if (exact) {
                    r.total++;
                    for (String mp : matchedHere) r.matched.merge(mp, 1, Integer::sum);
                    String key = groupKey(action);
                    Group g = r.groups.get(key);
                    if (g == null) { g = new Group(groupLabel(action)); r.groups.put(key, g); }
                    g.count++; g.seen++;
                    String nm = title(name);
                    if (g.cands.size() < CANDS) g.cands.add(nm);
                    else { int jc = rndC.nextInt(g.seen); if (jc < CANDS) g.cands.set(jc, nm); }
                    if (g.samples.size() < 3) g.samples.add(nm);
                    else { int j = rnd.nextInt(g.seen); if (j < 3 && !g.samples.contains(nm)) g.samples.set(j, nm); }   // reservoir sample
                } else if (relatedHere != null) {
                    for (String p : relatedHere) r.related.merge(p, 1, Integer::sum);
                }
            }
        }
    }

    private static boolean isNA(String a) { return a == null || a.trim().isEmpty() || a.trim().equalsIgnoreCase("NA") || a.trim().equalsIgnoreCase("N/A"); }
    private static String groupKey(String action) { return isNA(action) ? "" : action.toLowerCase(Locale.ROOT).replaceAll("[\\s']", ""); }
    static String groupLabel(String action) {
        if (isNA(action)) return "Combination or unclassified products";
        String a = action.trim().replace("&", " and ").replace("NSAID 's", "NSAIDs").replace("NSAID's", "NSAIDs")
                .replace("-PCM", " (paracetamol type)").replace(" PCM", " (paracetamol type)").replaceAll("\\s+", " ").replaceAll("[ ']+$", "");
        return a;
    }

    static String title(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(); boolean up = true;
        for (char ch : s.trim().toCharArray()) { b.append(up ? Character.toUpperCase(ch) : ch); up = ch == ' ' || ch == '-' || ch == '('; }
        return b.toString();
    }
    static String capitalize(String s) { return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // =====================================================================================================
    // 4. European database
    // =====================================================================================================

    static final class EuResult {
        final Query q; int products; final Map<String, Integer> substances = new HashMap<>();
        EuResult(Query q) { this.q = q; }
    }

    /** Authorised EMA products whose therapeutic area contains the illness as a whole word. */
    public static final class EuScan {
        private final List<EuResult> results = new ArrayList<>();
        public EuScan(List<Query> queries) { for (Query q : queries) results.add(new EuResult(q)); }

        public void accept(String inn, String activeSubstance, String status, String areas) {
            if (status == null || !status.trim().equalsIgnoreCase("authorised")) return;
            String[] parts = (areas == null ? "" : areas).split(";");
            String sub = (inn == null || inn.trim().isEmpty() ? activeSubstance : inn);
            sub = sub == null ? "" : sub.trim().toLowerCase(Locale.ROOT);
            for (EuResult r : results) {
                boolean hit = false;
                for (String p : parts) {
                    String a = clean(p);
                    for (String term : r.q.related) if (containsWord(a, term)) { hit = true; break; }
                    if (!hit) for (String t : r.q.targets) if (containsWord(a, t)) { hit = true; break; }
                    if (hit) break;
                }
                if (hit) { r.products++; if (!sub.isEmpty()) r.substances.merge(sub, 1, Integer::sum); }
            }
        }
    }

    /** Splits one CSV line (handles quotes). */
    public static List<String> parseCsvLine(String line, char sep) {
        List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder(); boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (q) { if (c == '"') { if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; } else q = false; } else cur.append(c); }
            else if (c == '"') q = true;
            else if (c == sep) { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        out.add(cur.toString());
        return out;
    }

    // =====================================================================================================
    // 5. The answer text
    // =====================================================================================================

    static String num(int n) { return String.format(Locale.US, "%,d", n); }

    /** "about 4,700" for speech: exact below 100, nearest 10 below 1,000, nearest 100 above. */
    static String approx(int n) {
        if (n < 100) return String.valueOf(n);
        int r = n < 1000 ? 10 : 100;
        return "about " + num(Math.round(n / (float) r) * r);
    }

    static final String SAFETY_SCREEN = "This is a list of what the database records for the condition. It is not a recommendation and not a prescription. "
            + "The right medicine and dose depend on age, pregnancy, allergies, other illnesses and other medicines being taken, so please ask a doctor or pharmacist before using any of them.";
    /** Said and shown with every medicine answer. */
    public static final String ADVICE = "All medicines should be taken on the advice of a Registered Medical Practitioner/Physician.";
    static final String SAFETY_SPOKEN = "This is reference information only, not medical advice. Please ask a doctor or pharmacist before taking any medicine.";

    /**
     * @param indian       result of the Indian scan, or null when it was not run
     * @param eu           result of the European scan, or null when it was not run
     * @param fdaRequested true when the person asked for the FDA database (it cannot be searched by illness)
     * @param disclaimer   the app's standard disclaimer sentence
     * @return {text for the screen, shorter text to read aloud}
     */
    public static String[] render(List<Query> queries, IndianScan indian, EuScan eu, boolean fdaRequested, String disclaimer) {
        return render(queries, indian, eu, fdaRequested, disclaimer, false);
    }

    /**
     * @param full false = the short answer (top 5 types, 3 related conditions); true = the long answer (up to 15 types)
     * @return {text for the screen, shorter text to read aloud}
     */
    public static String[] render(List<Query> queries, IndianScan indian, EuScan eu, boolean fdaRequested, String disclaimer, boolean full) {
        int maxTypes = full ? 15 : 5, maxRelated = full ? 6 : 3, maxSubs = full ? 15 : 5;
        StringBuilder screen = new StringBuilder(), spoken = new StringBuilder();
        if (fdaRequested) {
            screen.append("The FDA Drugs@FDA catalogue lists product names, active ingredients, forms and strengths; it does not provide a complete condition-to-medicine search. Some product-specific indications are available separately in FDA Drug Labels. "
                    + "Showing the Indian database condition search instead.\n\n");
            spoken.append("The FDA catalogue does not provide a complete condition-to-medicine search. Some product-specific indications are available in FDA Drug Labels. Using the Indian database condition search instead. ");
        }
        for (int qi = 0; qi < queries.size(); qi++) {
            Query q = queries.get(qi);
            screen.append("MEDICINES LISTED FOR: ").append(q.label.toUpperCase(Locale.ROOT));
            if (!q.form.isEmpty()) screen.append("  (").append(formLabel(q.form)).append(" only)");
            screen.append("\n");
            if (indian != null) renderIndian(indian.results.get(qi), screen, spoken, maxTypes, maxRelated);
            if (eu != null) renderEu(eu.results.get(qi), screen, spoken, maxSubs);
            if (!q.note.isEmpty()) {
                screen.append("⚠ ").append(q.note).append("\n");
                spoken.append(q.note).append(" ");
            }
            screen.append("\n");
        }
        if (indian != null && eu == null) {
            screen.append("Say \"European\" in your question to search the European list instead.\n\n");
        }
        screen.append("⚠ ").append(disclaimer).append("\n").append(SAFETY_SCREEN);
        spoken.append(SAFETY_SPOKEN).append(' ').append(ADVICE);
        return new String[]{screen.toString().trim(), spoken.toString().trim()};
    }

    /** True when at least one question found something (used to decide whether to ask which dosage form is wanted). */
    public static boolean hasResults(IndianScan indian, EuScan eu) {
        if (indian != null) for (QueryResult r : indian.results) if (r.totalAll > 0 || r.total > 0) return true;
        if (eu != null) for (EuResult r : eu.results) if (r.products > 0) return true;
        return false;
    }

    static String formLabel(String form) {
        if (form.equals("syrup")) return "syrups and other liquids";
        if (form.equals("drops")) return "drops";
        if (form.equals("powder")) return "powders and sachets";
        return form + "s";
    }

    private static void renderIndian(QueryResult r, StringBuilder screen, StringBuilder spoken, int maxTypes, int maxRelated) {
        screen.append("Indian Medical Database\n");
        String label = r.q.label.toLowerCase(Locale.ROOT);
        List<Group> gs = new ArrayList<>(r.groups.values());
        gs.sort((x, y) -> y.count - x.count);
        List<Map.Entry<String, Integer>> rel = new ArrayList<>(r.related.entrySet());
        rel.sort((x, y) -> y.getValue() - x.getValue());
        List<Map.Entry<String, Integer>> mt = new ArrayList<>(r.matched.entrySet());
        mt.sort((x, y) -> y.getValue() - x.getValue());
        if (r.q.unsupported) {
            screen.append("No medicine is recorded in this database for \"").append(label).append("\".\n");
            spoken.append("No medicine is recorded in the database for ").append(label).append(". ");
        } else if (r.total > 0) {
            if (r.q.nearest && !mt.isEmpty()) {
                StringBuilder near = new StringBuilder();
                for (int k = 0; k < Math.min(3, mt.size()); k++) near.append(k > 0 ? " and " : "").append(capitalize(mt.get(k).getKey()));
                screen.append("No medicine lists \"").append(label).append("\" itself as a use. The nearest recorded use is ").append(near).append(": ")
                        .append(num(r.total)).append(r.total == 1 ? " brand" : " brands");
            } else {
                screen.append(num(r.total)).append(r.total == 1 ? " brand lists" : " brands list").append(" this as a use");
            }
            if (!r.q.form.isEmpty()) screen.append(" (").append(formLabel(r.q.form)).append(" only; ").append(num(r.totalAll)).append(" in all forms)");
            screen.append(".\n");
            boolean reworded = !r.q.nearest && !mt.isEmpty() && (mt.size() > 1 || !mt.get(0).getKey().equalsIgnoreCase(r.q.label));
            if (reworded) {
                screen.append("Matched to the database's wording: ");
                for (int k = 0; k < Math.min(4, mt.size()); k++) screen.append(k > 0 ? "; " : "").append(capitalize(mt.get(k).getKey()));
                screen.append("\n");
            }
            if (r.q.nearest && !mt.isEmpty()) {
                spoken.append("The database has no use called ").append(label).append(". The nearest recorded use is ").append(mt.get(0).getKey())
                        .append(r.q.form.isEmpty() ? "" : ", " + formLabel(r.q.form)).append(", with ").append(approx(r.total)).append(" brands. ");
            } else {
                spoken.append("For ").append(label).append(r.q.form.isEmpty() ? "" : ", " + formLabel(r.q.form)).append(", the Indian database lists ")
                        .append(approx(r.total)).append(" brands");
                spoken.append(reworded ? ", listed as " + mt.get(0).getKey() + ". " : ". ");
            }

            Group unclassified = null; List<Group> classified = new ArrayList<>();
            for (Group g : gs) { if (g.label.startsWith("Combination or unclassified")) unclassified = g; else classified.add(g); }
            int shown = Math.min(maxTypes, classified.size());
            if (!classified.isEmpty()) {
                screen.append(classified.size() > shown || shown == maxTypes && classified.size() > maxTypes
                        ? "Top " + shown + " types, most brands first:\n" : (shown == 1 ? "Type of medicine:\n" : "By type of medicine:\n"));
            }
            int spokenGroups = 0;
            for (int i = 0; i < shown; i++) {
                Group g = classified.get(i);
                screen.append(i + 1).append(". ").append(g.label).append(" – ").append(num(g.count)).append(g.count == 1 ? " brand" : " brands");
                if (!g.samples.isEmpty()) screen.append("\n    e.g. ").append(join(g.samples));
                screen.append("\n");
                if (spokenGroups < 3) {
                    spokenGroups++;
                    spoken.append(spokenGroups == 1 ? "The most common types are " : "").append(g.label).append(", ").append(approx(g.count));
                    spoken.append(spokenGroups < Math.min(3, classified.size()) ? "; " : ". ");
                }
            }
            if (classified.size() > shown) screen.append("   … and ").append(classified.size() - shown).append(" more type")
                    .append(classified.size() - shown == 1 ? "" : "s").append(". Tap \"Show all types\".\n");
            if (unclassified != null) {
                screen.append("Also: ").append(unclassified.label).append(" – ").append(num(unclassified.count)).append(unclassified.count == 1 ? " brand" : " brands");
                if (!unclassified.samples.isEmpty()) screen.append("\n    e.g. ").append(join(unclassified.samples));
                screen.append("\n");
                spoken.append(classified.isEmpty() ? "These are all combination or unclassified products. " : capitalize(approx(unclassified.count)) + " more are combination or unclassified products. ");
            }
            Group lead = !classified.isEmpty() ? classified.get(0) : unclassified;
            if (lead != null && !lead.samples.isEmpty())
                spoken.append("For example, ").append(join(lead.samples.subList(0, Math.min(2, lead.samples.size())))).append(". ");
        } else if (r.totalAll > 0 && !r.q.form.isEmpty()) {
            screen.append("No ").append(formLabel(r.q.form)).append(" are listed for this use, but ").append(num(r.totalAll))
                    .append(" brands in other forms are. Ask again without \"").append(r.q.form).append("\" to see them.\n");
            spoken.append("No ").append(formLabel(r.q.form)).append(" are listed for ").append(label).append(", but ").append(approx(r.totalAll))
                    .append(" brands in other forms are. Ask again without the form. ");
        } else if (!rel.isEmpty()) {
            screen.append("No medicine has \"").append(label).append("\" itself as a listed use. Closest listed conditions:\n");
            spoken.append("No medicine in the Indian database lists ").append(label).append(" itself. ");
            int k = 0;
            for (Map.Entry<String, Integer> e : rel) {
                if (k++ >= maxRelated) break;
                screen.append("• ").append(capitalize(e.getKey())).append(" – ").append(num(e.getValue())).append(" brands\n");
            }
            spoken.append("The closest listed conditions are ").append(capitalizeList(rel, 3)).append(". Ask about one of them. ");
        } else if (label.startsWith("increase ")) {
            screen.append("The database lists medicines by illness or use. It has no use recorded for \"").append(label).append("\". "
                    + "Try the illness or deficiency instead, for example \"anemia\", \"vitamin d deficiency\" or \"male hypogonadism\".\n");
            spoken.append("The database has no use recorded for ").append(label).append(". Try the illness or deficiency instead. ");
        } else {
            screen.append("No medicine in this database lists \"").append(label).append("\" as a use. Try another word (for example \"high blood pressure\") or say the medicine's name.\n");
            spoken.append("I could not find ").append(label).append(" in the Indian database. Try another word or say the medicine name. ");
        }
        if (r.total > 0 && !rel.isEmpty()) {
            screen.append("Related conditions listed separately: ");
            int k = 0;
            for (Map.Entry<String, Integer> e : rel) { if (k++ >= maxRelated) break; screen.append(k > 1 ? "; " : "").append(capitalize(e.getKey())).append(" (").append(num(e.getValue())).append(")"); }
            screen.append("\n");
        }
    }

    private static void renderEu(EuResult r, StringBuilder screen, StringBuilder spoken, int maxSubs) {
        screen.append("European Medical Database (centrally authorised EMA products only; common older medicines such as paracetamol are not in this list)\n");
        if (r.products == 0) {
            screen.append("No authorised European product lists this condition.\n");
            spoken.append("The European list has no authorised product for ").append(r.q.label.toLowerCase(Locale.ROOT)).append(". ");
            return;
        }
        List<Map.Entry<String, Integer>> subs = new ArrayList<>(r.substances.entrySet());
        subs.sort((x, y) -> y.getValue() - x.getValue());
        screen.append(num(r.products)).append(r.products == 1 ? " authorised product across " : " authorised products across ").append(num(subs.size())).append(subs.size() == 1 ? " active substance" : " active substances")
                .append(subs.size() > maxSubs ? ". Top " + maxSubs + ", most products first:\n" : ":\n");
        spoken.append("The European list has ").append(r.products).append(r.products == 1 ? " authorised product for " : " authorised products for ").append(r.q.label.toLowerCase(Locale.ROOT)).append(". ");
        int k = 0;
        List<String> top = new ArrayList<>();
        for (Map.Entry<String, Integer> e : subs) {
            if (k >= maxSubs) break;
            k++;
            String fullName = e.getKey().replace(";", " + ");
            String nm = fullName.length() > 70 ? fullName.substring(0, 67) + "..." : fullName;
            screen.append(k).append(". ").append(capitalize(nm)).append(" (").append(e.getValue()).append(e.getValue() == 1 ? " product" : " products").append(")\n");
            if (top.size() < 3) top.add(capitalize(nm));
        }
        if (subs.size() > maxSubs) screen.append("   … and ").append(subs.size() - maxSubs).append(" more. Tap \"Show all types\".\n");
        spoken.append("Active substances include ").append(join(top)).append(". ");
    }

    private static String capitalizeList(List<Map.Entry<String, Integer>> rel, int max) {
        List<String> l = new ArrayList<>();
        for (Map.Entry<String, Integer> e : rel) { if (l.size() >= max) break; l.add(capitalize(e.getKey())); }
        return join(l);
    }

    private static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) { if (i > 0) b.append(i == l.size() - 1 ? " and " : ", "); b.append(l.get(i)); }
        return b.toString();
    }

    // =====================================================================================================
    // "Would you like more?": the answer shows 5 types; these are the following pages of 5
    // =====================================================================================================

    /**
     * The pages after the first answer: each page has the next {@code pageSize} types (Indian database) or active substances
     * (European list) of every question. Page text is {screen text, text to read aloud}; empty when the first answer already showed everything.
     */
    public static List<String[]> renderMorePages(List<Query> queries, IndianScan indian, EuScan eu, int pageSize, int maxPages, String disclaimer) {
        List<List<String[]>> perQuery = new ArrayList<>();      // per question: list of {label, "N brands", example}
        for (int qi = 0; qi < queries.size(); qi++) {
            List<String[]> items = new ArrayList<>();
            if (indian != null) {
                QueryResult r = indian.results.get(qi);
                List<Group> gs = new ArrayList<>(r.groups.values());
                gs.sort((x, y) -> y.count - x.count);
                for (Group g : gs) {
                    if (g.label.startsWith("Combination or unclassified")) continue;
                    items.add(new String[]{g.label, num(g.count) + (g.count == 1 ? " brand" : " brands"), join(g.samples),
                            approx(g.count) + (g.count == 1 ? " brand" : " brands"), g.samples.isEmpty() ? "" : g.samples.get(0)});
                }
            }
            if (eu != null) {
                EuResult r = eu.results.get(qi);
                List<Map.Entry<String, Integer>> subs = new ArrayList<>(r.substances.entrySet());
                subs.sort((x, y) -> y.getValue() - x.getValue());
                for (Map.Entry<String, Integer> e : subs) {
                    String nm = e.getKey().replace(";", " + ");
                    if (nm.length() > 70) nm = nm.substring(0, 67) + "...";
                    int c = e.getValue();
                    items.add(new String[]{capitalize(nm), c + (c == 1 ? " product" : " products"), "", c + (c == 1 ? " product" : " products"), ""});
                }
            }
            perQuery.add(items);
        }
        int pages = 0;
        for (List<String[]> items : perQuery) pages = Math.max(pages, (int) Math.ceil(Math.max(0, items.size() - pageSize) / (double) pageSize));
        pages = Math.min(pages, maxPages);
        List<String[]> out = new ArrayList<>();
        for (int p = 1; p <= pages; p++) {
            StringBuilder screen = new StringBuilder(), spoken = new StringBuilder();
            for (int qi = 0; qi < queries.size(); qi++) {
                List<String[]> items = perQuery.get(qi);
                int from = p * pageSize, to = Math.min(items.size(), from + pageSize);
                if (from >= items.size()) continue;
                String label = queries.get(qi).label;
                screen.append("MORE MEDICINES FOR: ").append(label.toUpperCase(Locale.ROOT)).append('\n');
                spoken.append("More types for ").append(label.toLowerCase(Locale.ROOT)).append(". ");
                for (int i = from; i < to; i++) {
                    String[] it = items.get(i);
                    screen.append(i + 1).append(". ").append(it[0]).append(" \u2013 ").append(it[1]).append('\n');
                    if (!it[2].isEmpty()) screen.append("    e.g. ").append(it[2]).append('\n');
                    spoken.append(it[0]).append(", ").append(it[3]);
                    if (!it[4].isEmpty()) spoken.append(", for example ").append(it[4]);
                    spoken.append(". ");
                }
                screen.append('\n');
            }
            screen.append("\u26A0 ").append(disclaimer);
            spoken.append(SAFETY_SPOKEN).append(' ').append(ADVICE);
            out.add(new String[]{screen.toString().trim(), spoken.toString().trim()});
        }
        return out;
    }


    /**
     * The medicines of the answer as a list (for "medicines for cough and cold, syrups"): one brand from each type in turn,
     * the biggest type first, so the first results are different kinds of medicine. Each item is {brand name, type label}
     * (the label is empty for combination or unclassified products). Several illnesses are mixed in turn.
     */
    public static List<String[]> candidates(IndianScan sc, int max) {
        List<List<Group>> perQuery = new ArrayList<>();
        for (QueryResult r : sc.results) {
            List<Group> gs = new ArrayList<>(r.groups.values());
            gs.sort((x, y) -> {
                boolean ux = x.label.startsWith("Combination or unclassified"), uy = y.label.startsWith("Combination or unclassified");
                if (ux != uy) return ux ? 1 : -1;                 // unclassified last
                return y.count - x.count;
            });
            perQuery.add(gs);
        }
        List<String[]> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int round = 0; out.size() < max; round++) {
            boolean any = false;
            for (List<Group> gs : perQuery) {
                for (Group g : gs) {
                    if (round >= g.cands.size()) continue;
                    any = true;
                    String nm = g.cands.get(round);
                    if (!seen.add(nm.toLowerCase(Locale.ROOT))) continue;
                    out.add(new String[]{nm, g.label.startsWith("Combination or unclassified") ? "" : g.label});
                    if (out.size() >= max) return out;
                }
            }
            if (!any) break;
        }
        return out;
    }
}
