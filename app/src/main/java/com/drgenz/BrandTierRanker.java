package com.drgenz;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ranks Indian medicines across 5 Brand Tiers (50 blockbuster brands) and
 * 5 Pharma Company Tiers (50 top IPM marketers), defaulting others to Tier 6.
 *
 * Ensures that searching high-volume salts (e.g. Paracetamol, Pantoprazole, Amoxicillin)
 * returns India's top 10 blockbuster brands first, the next 10 brands second, and so on.
 */
public final class BrandTierRanker {

    public static final int DEFAULT_TIER = 6;
    public static final int PAGE_SIZE = 10;

    // Exact 1-token or 2-token lowercase brand root -> Tier (1..5)
    private static final Map<String, Integer> BRAND_TIERS = new HashMap<>(256);

    // Memoizes raw TSV manufacturer string -> Tier (1..6) so 256k lines do O(1) lookups
    private static final ConcurrentHashMap<String, Integer> MANUFACTURER_CACHE =
            new ConcurrentHashMap<>(4096);

    private static final String[][] COMPANY_TIER_PATTERNS = {
        // Tier 1 (Top 1-10: ~47% of Indian domestic pharmaceutical market)
        {
            "sun pharma", "ranbaxy",
            "abbott", "novo nordisk",
            "cipla",
            "mankind",
            "torrent",
            "alkem", "cachet pharma",
            "intas",
            "lupin",
            "macleods",
            "dr. reddy", "dr reddy"
        },
        // Tier 2 (Top 11-20 IPM marketers)
        {
            "zydus",
            "aristo",
            "emcure",
            "glenmark",
            "glaxosmithkline", "gsk ", "gsk.", "gsk,",
            "ipca",
            "usv ", "usv pvt", "usv private", "usv ltd", "usv limited",
            "micro labs",
            "eris life", "eris oaknet", "eris pharma",
            "alembic"
        },
        // Tier 3 (Top 21-30 IPM marketers)
        {
            "pfizer",
            "fdc ltd", "fdc limited", "fdc",
            "sanofi",
            "ajanta pharma", "ajanta",
            "la renon",
            "himalaya",
            "corona remedies",
            "cadila pharma", // Distinct from Zydus Cadila
            "hetero",
            "franco-indian", "franco indian"
        },
        // Tier 4 (Top 31-40 IPM marketers)
        {
            "procter & gamble", "p&g health", "p&g", "merck",
            "eli lilly", "lilly",
            "indoco",
            "systopic",
            "blue cross",
            "medley pharma", "medley",
            "fourrts",
            "astrazeneca",
            "win-medicare", "win medicare",
            "samarth life", "samarth pharma", "samarth"
        },
        // Tier 5 (Top 41-50 IPM marketers)
        {
            "j.b. chemicals", "jb chemicals", "j b chemicals", "jb pharma",
            "hegde & hegde", "hegde and hegde",
            "bharat serums",
            "novartis",
            "bayer",
            "biocon",
            "wockhardt",
            "apex lab", "apex laboratories",
            "zuventus",
            "wallace pharma", "wallace",
            "morepen"
        }
    };

    static {
        // Tier 1: Top 1-10 Selling Medicine Brands in India
        putBrands(1,
                "foracort", "augmentin", "glycomet-gp", "glycomet gp", "glycomet",
                "mounjaro", "pan", "pan-40", "pan 40", "thyronorm", "udiliv",
                "ryzodeg", "liv-52", "liv.52", "liv 52", "zerodol-sp", "zerodol sp", "zerodol");

        // Tier 2: Top 11-20 Selling Medicine Brands in India
        putBrands(2,
                "clavam", "duolin", "mixtard", "pan-d", "pan d",
                "monocef", "monocef-o", "monocef o", "betadine", "electral", "budecort",
                "cilacar", "cilacar-t", "cilacar t", "manforce");

        // Tier 3: Top 21-30 Selling Medicine Brands in India + Top OTC Blockbusters
        putBrands(3,
                "telma", "telma-h", "telma h", "telma-am", "telma am",
                "lantus", "rosuvas", "rybelsus", "shelcal", "shelcal-500", "shelcal 500", "shelcal-xt", "shelcal xt",
                "duphaston", "becosules", "dolo", "dolo-650", "dolo 650", "calpol", "januvia",
                "crocin", "saridon", "disprin", "voveran", "brufen", "naprosyn");

        // Tier 4: Top 31-40 Selling Medicine Brands in India
        putBrands(4,
                "azithral", "moxikind-cv", "moxikind cv", "moxikind",
                "omez", "omez-dsr", "omez dsr", "aciloc", "rantac",
                "t-bact", "t bact", "novomix", "chymoral", "chymoral forte",
                "asthalin", "vertin",
                "pantocid", "pantocid-dsr", "pantocid dsr", "razo", "razo-d", "razo d",
                "meftal", "meftal-p", "meftal p", "meftal-spas", "meftal spas",
                "ketorol", "nucoxia", "cyclopam", "drotin", "emeset", "domstal",
                "amaryl", "atorva", "tonact", "zifi", "ciplox");

        // Tier 5: Top 41-50 Selling Medicine Brands in India
        putBrands(5,
                "dexorange", "montair-lc", "montair lc", "montair",
                "allegra", "ecosprin", "ecosprin-av", "ecosprin av",
                "taxim-o", "taxim o", "taxim", "stamlo", "combiflam",
                "neurobion", "neurobion forte", "unienzyme", "zincovit",
                "sinarest", "wikoryl", "otrivin", "ascoril", "benadryl",
                "gelusil", "digene", "roko", "flagyl", "duphalac", "dulcolax",
                "lasix", "dytor", "aldactone", "volini", "moov", "supradyn");
    }

    private static void putBrands(int tier, String... roots) {
        for (String root : roots) {
            String lower = root.toLowerCase(Locale.ROOT).trim();
            BRAND_TIERS.put(lower, tier);
            if (lower.contains("-")) {
                BRAND_TIERS.put(lower.replace('-', ' '), tier);
            }
        }
    }

    private BrandTierRanker() {}

    /**
     * Resolves Brand Tier (1..5, or 6) from column 0 (`key`, lower-case) or product name.
     * Checks exact full name, then 2-token root (e.g. "pan 40", "dolo 650"), then 1-token root ("pan", "dolo").
     */
    public static int getBrandTier(String lowerKey) {
        if (lowerKey == null || lowerKey.isEmpty()) return DEFAULT_TIER;

        String norm = lowerKey.toLowerCase(Locale.ROOT).trim();
        Integer exact = BRAND_TIERS.get(norm);
        if (exact != null) return exact;

        // Try replacing hyphens with spaces for lookup
        if (norm.contains("-")) {
            Integer hyphenTier = BRAND_TIERS.get(norm.replace('-', ' '));
            if (hyphenTier != null) return hyphenTier;
        }

        int firstSpace = norm.indexOf(' ');
        if (firstSpace < 0) {
            return DEFAULT_TIER;
        }

        int secondSpace = norm.indexOf(' ', firstSpace + 1);
        String twoTokens = (secondSpace < 0) ? norm : norm.substring(0, secondSpace);
        Integer twoTokenTier = BRAND_TIERS.get(twoTokens);
        if (twoTokenTier != null) {
            return twoTokenTier;
        }
        if (twoTokens.contains("-")) {
            Integer twoTokenHyphen = BRAND_TIERS.get(twoTokens.replace('-', ' '));
            if (twoTokenHyphen != null) return twoTokenHyphen;
        }

        String firstToken = norm.substring(0, firstSpace);
        Integer oneTokenTier = BRAND_TIERS.get(firstToken);
        if (oneTokenTier != null) {
            return oneTokenTier;
        }

        return DEFAULT_TIER;
    }

    /**
     * Resolves Pharma Company Tier (1..5, or 6) from manufacturer column.
     */
    public static int getCompanyTier(String manufacturer) {
        if (manufacturer == null || manufacturer.isEmpty()) return DEFAULT_TIER;

        Integer cached = MANUFACTURER_CACHE.get(manufacturer);
        if (cached != null) return cached;

        String lower = manufacturer.toLowerCase(Locale.ROOT).trim();
        int resolved = DEFAULT_TIER;
        outer:
        for (int tierIdx = 0; tierIdx < COMPANY_TIER_PATTERNS.length; tierIdx++) {
            for (String pattern : COMPANY_TIER_PATTERNS[tierIdx]) {
                if (lower.contains(pattern)) {
                    resolved = tierIdx + 1;
                    break outer;
                }
            }
        }
        if (MANUFACTURER_CACHE.size() < 8192) {
            MANUFACTURER_CACHE.put(manufacturer, resolved);
        }
        return resolved;
    }

    /**
     * Packs priority into a single primitive int (lower score = higher rank).
     * Order:
     *  1. matchType: 0 = exact/prefix brand match, 1 = substring brand match, 2 = composition/salt match
     *  2. brandTier: 1..5 (Top 50 brands), 6 = others
     *  3. companyTier: 1..5 (Top 50 companies), 6 = others
     *  4. nameLength: shorter base formulations beat long variants
     */
    public static int computeRankScore(
            String lowerKey, String manufacturer, String lowerQuery, boolean matchedName) {
        int brandTier = getBrandTier(lowerKey);
        int companyTier = getCompanyTier(manufacturer);
        boolean starts = matchedName && lowerKey != null && lowerQuery != null
                && !lowerQuery.isEmpty() && lowerKey.startsWith(lowerQuery);

        int bucket;
        if (brandTier <= 5 && starts) {
            bucket = 0; // Exact/prefix match of a blockbuster brand (e.g. "pan" -> Pan 40, Pan-D)
        } else if (brandTier <= 3) {
            bucket = 1; // Top OTC & IPM blockbuster brands (Dolo 650, Crocin, Calpol, Saridon, Disprin)
        } else if (brandTier <= 5) {
            bucket = 2; // Tier 4-5 blockbuster brands (Combiflam, Azithral, Ecosprin, Pantocid)
        } else if (starts) {
            bucket = 3; // Unranked brand prefix match
        } else if (matchedName) {
            bucket = 4; // Unranked brand substring match
        } else {
            bucket = 5; // Unranked composition / salt match
        }

        int clampedLen = (lowerKey == null) ? 0 : Math.min(lowerKey.length(), 255);

        return (bucket << 20)
                | (brandTier << 16)
                | (companyTier << 12)
                | clampedLen;
    }

    /**
     * Compares two PriceItem instances by form rank (tablets/capsules first),
     * brand tier, company tier, match quality, price, and name.
     */
    public static int compare(PriceItem a, PriceItem b, String lowerQuery) {
        int fa = MedOrder.formRank(a.name + " " + a.pack), fb = MedOrder.formRank(b.name + " " + b.pack);
        if (fa != fb) return fa < fb ? -1 : 1;

        String q = lowerQuery == null ? "" : lowerQuery.toLowerCase(Locale.ROOT).trim();
        boolean ma = a.key.contains(q);
        boolean mb = b.key.contains(q);

        int sa = computeRankScore(a.key, a.maker, q, ma);
        int sb = computeRankScore(b.key, b.maker, q, mb);
        if (sa != sb) return Integer.compare(sa, sb);

        int c = Double.compare(a.mrp, b.mrp);
        return c != 0 ? c : a.key.compareTo(b.key);
    }

    /**
     * Sorts a list of PriceItems in place using tiered brand ranking.
     */
    public static void sort(List<PriceItem> items, final String lowerQuery) {
        if (items == null || items.size() <= 1) return;
        Collections.sort(items, (a, b) -> compare(a, b, lowerQuery));
    }

    /**
     * Slices items into batches of PAGE_SIZE (10 items).
     */
    public static <T> List<T> getPage(List<T> sortedItems, int pageIndex) {
        if (sortedItems == null || sortedItems.isEmpty()) return Collections.emptyList();
        int from = pageIndex * PAGE_SIZE;
        if (from >= sortedItems.size()) return Collections.emptyList();
        int to = Math.min(from + PAGE_SIZE, sortedItems.size());
        return sortedItems.subList(from, to);
    }
}
