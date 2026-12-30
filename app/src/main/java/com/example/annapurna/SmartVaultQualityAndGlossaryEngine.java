// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Offline vault quality, structured natural language search, and contextual
 * multilingual Indian kitchen glossary across English, Hindi, Marathi,
 * Gujarati, Tamil, and Bengali.
 */
public final class SmartVaultQualityAndGlossaryEngine {

    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final List<String> KEY_CHECK_INGREDIENTS = Arrays.asList(
            "paneer", "chicken", "fish", "mutton", "egg", "dal", "rajma", "chole",
            "rice", "potato", "aloo", "spinach", "palak", "onion", "tomato", "curd",
            "yogurt", "cashew", "coconut", "milk", "cream", "garlic", "ginger"
    );

    public static final class GlossaryEntry {
        public final String canonicalKey;
        public final String[] aliases;
        public final String en;
        public final String hi;
        public final String mr;
        public final String gu;
        public final String ta;
        public final String bn;
        public final String flavorNote;
        public final String quickSwap;

        public GlossaryEntry(
                @NonNull String canonicalKey,
                @NonNull String[] aliases,
                @NonNull String en,
                @NonNull String hi,
                @NonNull String mr,
                @NonNull String gu,
                @NonNull String ta,
                @NonNull String bn,
                @NonNull String flavorNote,
                @NonNull String quickSwap) {
            this.canonicalKey = canonicalKey;
            this.aliases = aliases;
            this.en = en;
            this.hi = hi;
            this.mr = mr;
            this.gu = gu;
            this.ta = ta;
            this.bn = bn;
            this.flavorNote = flavorNote;
            this.quickSwap = quickSwap;
        }

        @NonNull
        public String labelForLocale(@Nullable String localeCode) {
            String code = localeCode == null ? "en" : localeCode.toLowerCase(Locale.ROOT);
            if (code.startsWith("hi")) return hi;
            if (code.startsWith("mr")) return mr;
            if (code.startsWith("gu")) return gu;
            if (code.startsWith("ta")) return ta;
            if (code.startsWith("bn")) return bn;
            return en;
        }

        @NonNull
        public String fullCardText() {
            return en + "\n"
                    + "HI: " + hi + " | MR: " + mr + "\n"
                    + "GU: " + gu + " | TA: " + ta + " | BN: " + bn + "\n"
                    + "Flavor: " + flavorNote + "\n"
                    + "Swap: " + quickSwap;
        }
    }

    private static final List<GlossaryEntry> GLOSSARY = Collections.unmodifiableList(Arrays.asList(
            new GlossaryEntry("bhindi", new String[]{"bhindi", "okra", "ladyfinger"},
                    "Okra (Ladyfinger)", "भिंडी", "भेंडी", "ભીંડા", "வெண்டைக்காய்", "ঢেঁড়স",
                    "Mild grassy vegetable that turns crisp when seared dry.", "Green beans or zucchini"),
            new GlossaryEntry("baingan", new String[]{"baingan", "brinjal", "eggplant", "aubergine"},
                    "Eggplant (Brinjal)", "बैंगन", "वांगे", "રીંગણ", "கத்திரிக்காய்", "বেগুন",
                    "Tender smoky flesh great for roasting and thick gravies.", "Zucchini or mushrooms"),
            new GlossaryEntry("methi", new String[]{"methi", "fenugreek"},
                    "Fenugreek Leaves/Seeds", "मेथी", "मेथी", "મેથી", "வெந்தயம்", "মেথি",
                    "Warm bittersweet herb lifting breads, dals, and curries.", "Spinach plus a pinch of celery seed"),
            new GlossaryEntry("lauki", new String[]{"lauki", "doodhi", "bottle gourd"},
                    "Bottle Gourd", "लौकी", "दुधी भोपळा", "દૂધી", "சுரைக்காய்", "লাউ",
                    "Light watery gourd ideal for comforting sabzis and kofta.", "Zucchini or ridge gourd"),
            new GlossaryEntry("hing", new String[]{"hing", "asafoetida"},
                    "Asafoetida", "हींग", "हिंग", "હિંગ", "பெருங்காயம்", "হিং",
                    "Savory onion garlic aroma unlocked in hot oil or ghee.", "Extra garlic powder (non Jain)"),
            new GlossaryEntry("kokum", new String[]{"kokum"},
                    "Kokum", "कोकम", "कोकम", "કોકમ", "கோகும்", "কোকুম",
                    "Bright coastal fruity tang with soft ruby color.", "Tamarind pulp or amchur"),
            new GlossaryEntry("ajwain", new String[]{"ajwain", "carom seed"},
                    "Carom Seeds", "अजवाइन", "ओवा", "અજમો", "ஓமம்", "জোয়ান",
                    "Bold thyme like aroma great in parathas and pakoras.", "Thyme or cumin seeds"),
            new GlossaryEntry("saunf", new String[]{"saunf", "fennel seed"},
                    "Fennel Seeds", "सौंफ", "बडीशेप", "વરિયાળી", "சோம்பு", "মৌরি",
                    "Sweet licorice warmth in biryanis, pickles, and chai.", "Anise seed or crushed coriander"),
            new GlossaryEntry("til", new String[]{"til", "sesame"},
                    "Sesame Seeds", "तिल", "तीळ", "તલ", "எள்ளு", "তিল",
                    "Nutty toasted crunch for chutneys, laddoos, and curries.", "Crushed roasted peanuts"),
            new GlossaryEntry("jeera", new String[]{"jeera", "cumin"},
                    "Cumin Seeds", "जीरा", "जिरे", "જીરું", "சீரகம்", "জিরা",
                    "Earthy smoky backbone of everyday Indian tempering.", "Caraway or coriander powder"),
            new GlossaryEntry("haldi", new String[]{"haldi", "turmeric"},
                    "Turmeric", "हल्दी", "हळद", "હળદર", "மஞ்சள்", "হলুদ",
                    "Golden earthy spice with subtle peppery warmth.", "Saffron pinch (color only)"),
            new GlossaryEntry("besan", new String[]{"besan", "gram flour", "chickpea flour"},
                    "Chickpea Flour", "बेसन", "बेसन", "ચણાનો લોટ", "கடலை மாவு", "বেসন",
                    "Nutty gluten free flour for batters, kadhi, and ladoo.", "Rice flour plus lentil flour"),
            new GlossaryEntry("kadhi_patta", new String[]{"kadhi patta", "curry leaf", "curry leaves"},
                    "Curry Leaves", "कड़ी पत्ता", "कढीपत्ता", "મીઠો લીમડો", "கறிவேப்பிலை", "কারিপাতা",
                    "Citrusy toasted aroma in South Indian and Gujarati tadka.", "Lime zest plus pinch of basil"),
            new GlossaryEntry("imli", new String[]{"imli", "tamarind"},
                    "Tamarind", "इमली", "चिंच", "આમલી", "புளி", "তেঁতুল",
                    "Deep sweet tart backbone for sambar, rasam, and chaat.", "Kokum or lemon juice plus jaggery"),
            new GlossaryEntry("gur", new String[]{"gur", "jaggery"},
                    "Jaggery", "गुड़", "गूळ", "ગોળ", "வெல்லம்", "গুড়",
                    "Caramelized unrefined cane sweetness balancing tang.", "Dark brown sugar"),
            new GlossaryEntry("ragi", new String[]{"ragi", "finger millet", "nachni"},
                    "Finger Millet", "रागी", "नाचणी", "નાગલી", "கேழ்வரகு", "রাগী",
                    "Calcium rich earthy millet great for rotis and porridge.", "Jowar or whole wheat flour"),
            new GlossaryEntry("elaichi", new String[]{"elaichi", "cardamom"},
                    "Green Cardamom", "इलायची", "वेलची", "એલચી", "ஏலக்காய்", "এলাচ",
                    "Floral sweet perfume for chai, kheer, and biryanis.", "Nutmeg pinch or cinnamon"),
            new GlossaryEntry("dalchini", new String[]{"dalchini", "cinnamon"},
                    "Cinnamon Bark", "दालचीनी", "दालचिनी", "તજ", "பட்டை", "দারুচিনি",
                    "Sweet woody warmth in whole spice rice and curries.", "Cassia bark or allspice"),
            new GlossaryEntry("poha", new String[]{"poha", "flattened rice"},
                    "Flattened Rice", "पोहा", "पोहे", "પૌંઆ", "அவல்", "চিঁড়ে",
                    "Quick soaking rice flakes for crisp savory breakfasts.", "Soaked puffed rice or oats")
    ));

    private SmartVaultQualityAndGlossaryEngine() {
    }

    // ------------------------------------------------------------------
    // #23 Step Prerequisite and Missing Ingredient Checker
    // ------------------------------------------------------------------

    public static final class PrerequisiteReport {
        public final List<String> unusedListedIngredients;
        public final List<String> unlistedStepIngredients;

        public PrerequisiteReport(
                @NonNull List<String> unusedListedIngredients,
                @NonNull List<String> unlistedStepIngredients) {
            this.unusedListedIngredients = unusedListedIngredients;
            this.unlistedStepIngredients = unlistedStepIngredients;
        }

        public boolean isClean() {
            return unusedListedIngredients.isEmpty() && unlistedStepIngredients.isEmpty();
        }
    }

    @NonNull
    public static PrerequisiteReport checkStepPrerequisites(@Nullable RecipeEntity recipe) {
        List<String> unused = new ArrayList<>();
        List<String> unlisted = new ArrayList<>();
        if (recipe == null) {
            return new PrerequisiteReport(unused, unlisted);
        }
        String ing = safeLower(recipe.getIngredients());
        String steps = safeLower(recipe.getInstructions());
        if (ing.isEmpty() || steps.isEmpty()) {
            return new PrerequisiteReport(unused, unlisted);
        }

        for (String item : KEY_CHECK_INGREDIENTS) {
            boolean inIng = containsWord(ing, item);
            boolean inSteps = containsWord(steps, item);
            if (inIng && !inSteps) {
                unused.add(item);
            } else if (!inIng && inSteps) {
                unlisted.add(item);
            }
        }
        return new PrerequisiteReport(unused, unlisted);
    }

    // ------------------------------------------------------------------
    // #24 Cross Recipe Quantity Outlier Detector
    // ------------------------------------------------------------------

    @NonNull
    public static List<String> detectQuantityOutliers(@Nullable RecipeEntity recipe) {
        List<String> warnings = new ArrayList<>();
        if (recipe == null) return warnings;

        String ing = safe(recipe.getIngredients());
        for (String rawLine : ing.split("\\r?\\n")) {
            String lower = rawLine.trim().toLowerCase(Locale.ROOT);
            if (lower.isEmpty()) continue;
            double qty = parseLeadingNumber(lower);
            if (qty <= 0) continue;

            if (lower.contains("salt") && lower.contains("cup") && qty >= 0.5) {
                warnings.add("Unusually high salt quantity: " + rawLine.trim());
            } else if (lower.contains("baking powder") && (lower.contains("tbsp") || lower.contains("tablespoon")) && qty >= 4) {
                warnings.add("Unusually high baking powder quantity: " + rawLine.trim());
            } else if (lower.contains("turmeric") && (lower.contains("tbsp") || lower.contains("tablespoon")) && qty >= 5) {
                warnings.add("Unusually high turmeric quantity: " + rawLine.trim());
            } else if (lower.contains("oil") && lower.contains("cup") && qty >= 4 && !lower.contains("deep fry")) {
                warnings.add("High oil volume check (unless deep frying): " + rawLine.trim());
            }
        }

        if (recipe.getCookTimeMinutes() >= 360) {
            warnings.add("Long cook time (" + recipe.getCookTimeMinutes() + " min): verify minutes vs hours.");
        }
        return warnings;
    }

    // ------------------------------------------------------------------
    // #25 Smart Vault Health Dashboard (Fixable Queue)
    // ------------------------------------------------------------------

    public static final class VaultHealthIssue {
        public final int recipeId;
        public final String recipeName;
        public final String issue;

        public VaultHealthIssue(int recipeId, @NonNull String recipeName, @NonNull String issue) {
            this.recipeId = recipeId;
            this.recipeName = recipeName;
            this.issue = issue;
        }
    }

    public static final class VaultHealthReport {
        public final int totalRecipes;
        public final int healthyRecipes;
        public final List<VaultHealthIssue> issues;

        public VaultHealthReport(
                int totalRecipes,
                int healthyRecipes,
                @NonNull List<VaultHealthIssue> issues) {
            this.totalRecipes = totalRecipes;
            this.healthyRecipes = healthyRecipes;
            this.issues = issues;
        }
    }

    @NonNull
    public static VaultHealthReport auditVaultHealth(@Nullable List<RecipeEntity> vault) {
        List<VaultHealthIssue> issues = new ArrayList<>();
        if (vault == null || vault.isEmpty()) {
            return new VaultHealthReport(0, 0, issues);
        }
        int healthy = 0;
        for (int i = 0; i < vault.size(); i++) {
            RecipeEntity r = vault.get(i);
            if (r == null) continue;
            int before = issues.size();
            String name = safe(r.getName()).isEmpty() ? ("Recipe #" + r.getId()) : r.getName();

            if (r.getCookTimeMinutes() <= 0 && r.getPrepTimeMinutes() <= 0) {
                issues.add(new VaultHealthIssue(r.getId(), name, "Missing prep and cook time"));
            }
            if (r.getServings() <= 0) {
                issues.add(new VaultHealthIssue(r.getId(), name, "Missing servings count"));
            }
            if (safe(r.getThumbnailUrl()).trim().isEmpty() && safe(r.getVideoPath()).trim().isEmpty()) {
                issues.add(new VaultHealthIssue(r.getId(), name, "No cover photo or media link"));
            }
            List<String> outliers = detectQuantityOutliers(r);
            for (String o : outliers) {
                issues.add(new VaultHealthIssue(r.getId(), name, o));
            }
            double cal = parseLeadingNumber(safe(r.getCalories()));
            double p = parseLeadingNumber(safe(r.getProtein()));
            double c = parseLeadingNumber(safe(r.getCarbs()));
            double f = parseLeadingNumber(safe(r.getFats()));
            if (cal > 0 && (p > 0 || c > 0 || f > 0)) {
                SmartPantryAndNutritionBrainUtil.AtwaterAudit audit =
                        SmartPantryAndNutritionBrainUtil.auditAtwaterEnergy(cal, p, c, f);
                if (!audit.credible) {
                    issues.add(new VaultHealthIssue(r.getId(), name, audit.issueSummary));
                }
            }
            PrerequisiteReport pre = checkStepPrerequisites(r);
            if (!pre.unusedListedIngredients.isEmpty()) {
                issues.add(new VaultHealthIssue(r.getId(), name,
                        "Listed but missing from steps: " + pre.unusedListedIngredients.get(0)));
            }
            if (issues.size() == before) {
                healthy++;
            }
        }
        return new VaultHealthReport(vault.size(), healthy, issues);
    }

    // ------------------------------------------------------------------
    // #26 Structured Natural Language Vault Q&A
    // ------------------------------------------------------------------

    @NonNull
    public static List<RecipeEntity> answerNaturalVaultQuery(
            @Nullable String rawQuery,
            @Nullable List<RecipeEntity> vault,
            long nowMillis) {
        List<RecipeEntity> out = new ArrayList<>();
        if (rawQuery == null || rawQuery.trim().isEmpty() || vault == null || vault.isEmpty()) {
            return out;
        }
        String q = rawQuery.trim().toLowerCase(Locale.ROOT);
        int maxMinutes = extractMaxMinutes(q);
        boolean highProtein = q.contains("high protein") || q.contains("protein rich");
        boolean lowCal = q.contains("low cal") || q.contains("light") || q.contains("under 400");
        boolean vegOnly = containsWord(q, "veg") || q.contains("vegetarian");
        boolean notCookedRecently = q.contains("not cooked") || q.contains("haven't cooked")
                || q.contains("long time") || q.contains("forgotten");

        List<String> mustTokens = extractQueryKeywords(q);
        long staleCutoff = nowMillis - (60L * DAY_MS);

        for (RecipeEntity r : vault) {
            if (r == null) continue;
            String blob = safeLower(r.getName()) + " " + safeLower(r.getCategory()) + " "
                    + safeLower(r.getIngredients()) + " " + safeLower(r.getDietaryTags());

            if (maxMinutes > 0) {
                int total = r.getPrepTimeMinutes() + r.getCookTimeMinutes();
                if (total <= 0 || total > maxMinutes) continue;
            }
            if (highProtein && parseLeadingNumber(safe(r.getProtein())) < 15) continue;
            if (lowCal) {
                double kc = parseLeadingNumber(safe(r.getCalories()));
                if (kc <= 0 || kc > 400) continue;
            }
            if (vegOnly && containsAny(blob, Arrays.asList("chicken", "mutton", "fish", "prawn", "egg "))) {
                if (!blob.contains("eggless")) continue;
            }
            if (notCookedRecently && r.getLastCookedAtMillis() >= staleCutoff) continue;

            boolean tokensOk = true;
            for (String tok : mustTokens) {
                if (!blob.contains(tok)) {
                    tokensOk = false;
                    break;
                }
            }
            if (tokensOk) {
                out.add(r);
            }
        }
        return out;
    }

    private static int extractMaxMinutes(String q) {
        if (q.contains("quick") || q.contains("fast")) return 30;
        int under = q.indexOf("under ");
        if (under >= 0) {
            int val = (int) parseLeadingNumber(q.substring(under + 6));
            if (val > 0 && val <= 180) return val;
        }
        return 0;
    }

    private static List<String> extractQueryKeywords(String q) {
        List<String> stop = Arrays.asList(
                "quick", "fast", "high", "protein", "rich", "low", "cal", "calorie", "calories",
                "light", "veg", "vegetarian", "under", "min", "mins", "minute", "minutes",
                "dinner", "dinners", "lunch", "breakfast", "meal", "meals", "recipe", "recipes",
                "dish", "dishes", "using", "with", "and", "or", "in", "for", "the", "not",
                "cooked", "haven't", "have", "i", "what", "show", "me", "find", "months", "month", "2"
        );
        List<String> out = new ArrayList<>();
        for (String raw : q.split("\\s+")) {
            String tok = raw.replaceAll("[^a-z0-9]", "");
            if (tok.length() < 3) continue;
            if (stop.contains(tok)) continue;
            if (isAllDigits(tok)) continue;
            out.add(tok);
        }
        return out;
    }

    // ------------------------------------------------------------------
    // #28 Contextual Multilingual Kitchen Glossary
    // ------------------------------------------------------------------

    @NonNull
    public static List<GlossaryEntry> findGlossaryTerms(@Nullable String text) {
        List<GlossaryEntry> hits = new ArrayList<>();
        String lower = safeLower(text);
        if (lower.isEmpty()) return hits;
        for (GlossaryEntry entry : GLOSSARY) {
            for (String alias : entry.aliases) {
                if (containsWord(lower, alias)) {
                    hits.add(entry);
                    break;
                }
            }
        }
        return hits;
    }

    @NonNull
    public static List<GlossaryEntry> getAllGlossaryEntries() {
        return GLOSSARY;
    }

    private static double parseLeadingNumber(@Nullable String s) {
        if (s == null || s.isEmpty()) return 0;
        StringBuilder buf = new StringBuilder();
        boolean started = false;
        boolean dot = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isDigit(ch)) {
                buf.append(ch);
                started = true;
            } else if (ch == '.' && started && !dot) {
                buf.append(ch);
                dot = true;
            } else if (started) {
                break;
            }
        }
        if (buf.length() == 0) return 0;
        try {
            return Double.parseDouble(buf.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean containsWord(String haystack, String word) {
        int idx = haystack.indexOf(word);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !Character.isLetterOrDigit(haystack.charAt(idx - 1));
            int end = idx + word.length();
            boolean rightOk = end >= haystack.length() || !Character.isLetterOrDigit(haystack.charAt(end));
            if (leftOk && rightOk) return true;
            idx = haystack.indexOf(word, idx + 1);
        }
        return false;
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static boolean isAllDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return !s.isEmpty();
    }

    @NonNull
    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }

    @NonNull
    private static String safeLower(@Nullable String s) {
        return safe(s).toLowerCase(Locale.ROOT);
    }
}
