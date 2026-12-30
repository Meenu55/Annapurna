// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fully offline ingredient-based macro and micronutrient estimator tailored to
 * Indian and global home cooking.
 *
 * <p>Covers spoken English/Hindi/Hinglish quantities, Indian kitchen units
 * (katori, chammach, mutthi, tola, pav, glass), ingredient-specific density
 * conversions, dual-unit deduplication, preparation modifier stripping,
 * synonym matching (dhaniya/coriander, dahi/curd, besan/gram flour, etc.),
 * raw vs cooked distinctions, deep-frying oil absorption guards, negligible
 * spice handling, duplicate ingredient merging, cooking-method adjustments,
 * user custom overrides, and per-ingredient confidence breakdowns.
 */
public final class OfflineMacroEstimator {

    public static final class FoodProfile {
        public final String canonicalName;
        public final double kcalPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatsPer100g;
        public final double fiberPer100g;
        public final double sodiumMgPer100g;
        public final double gramsPerCup;
        public final double gramsPerPiece;

        FoodProfile(String canonicalName, double kcal, double protein, double carbs,
                    double fats, double fiber, double sodiumMg,
                    double gramsPerCup, double gramsPerPiece) {
            this.canonicalName = canonicalName;
            this.kcalPer100g = kcal;
            this.proteinPer100g = protein;
            this.carbsPer100g = carbs;
            this.fatsPer100g = fats;
            this.fiberPer100g = fiber;
            this.sodiumMgPer100g = sodiumMg;
            this.gramsPerCup = gramsPerCup;
            this.gramsPerPiece = gramsPerPiece;
        }
    }

    public static final class IngredientRow {
        public final String rawLine;
        public final String groupHeading;
        public final String cleanedName;
        public final double quantity;
        public final String unit;
        public final double estimatedGrams;
        public final double calories;
        public final double protein;
        public final double carbs;
        public final double fats;
        public final double fiber;
        public final double sodiumMg;
        public final boolean matched;
        public final boolean negligible;
        public boolean includedInMacros;
        public final String note;

        IngredientRow(String rawLine, String groupHeading, String cleanedName,
                      double quantity, String unit, double estimatedGrams,
                      double calories, double protein, double carbs, double fats,
                      double fiber, double sodiumMg,
                      boolean matched, boolean negligible, boolean includedInMacros, String note) {
            this.rawLine = rawLine;
            this.groupHeading = groupHeading;
            this.cleanedName = cleanedName;
            this.quantity = quantity;
            this.unit = unit;
            this.estimatedGrams = estimatedGrams;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
            this.fiber = fiber;
            this.sodiumMg = sodiumMg;
            this.matched = matched;
            this.negligible = negligible;
            this.includedInMacros = includedInMacros;
            this.note = note != null ? note : "";
        }
    }

    public static final class MacroEstimate {
        public final List<IngredientRow> rows;
        public final int servings;
        public final double caloriesPerServing;
        public final double proteinPerServing;
        public final double carbsPerServing;
        public final double fatsPerServing;
        public final double fiberPerServing;
        public final double sodiumMgPerServing;
        public final int matchedCount;
        public final int countedTotal;
        public final List<String> unmatchedIngredients;
        public final String cookingMethodNote;

        MacroEstimate(List<IngredientRow> rows, int servings,
                      double caloriesPerServing, double proteinPerServing,
                      double carbsPerServing, double fatsPerServing,
                      double fiberPerServing, double sodiumMgPerServing,
                      int matchedCount, int countedTotal,
                      List<String> unmatchedIngredients, String cookingMethodNote) {
            this.rows = rows;
            this.servings = servings;
            this.caloriesPerServing = caloriesPerServing;
            this.proteinPerServing = proteinPerServing;
            this.carbsPerServing = carbsPerServing;
            this.fatsPerServing = fatsPerServing;
            this.fiberPerServing = fiberPerServing;
            this.sodiumMgPerServing = sodiumMgPerServing;
            this.matchedCount = matchedCount;
            this.countedTotal = countedTotal;
            this.unmatchedIngredients = unmatchedIngredients;
            this.cookingMethodNote = cookingMethodNote;
        }

        public String confidenceSummary(Context context) {
            if (context == null) {
                return "";
            }

            if (countedTotal == 0) {
                return context.getString(
                        R.string.import_tools_macro_confidence_no_ingredients);
            }

            if (unmatchedIngredients.isEmpty()) {
                return context.getResources().getQuantityString(
                        R.plurals.import_tools_macro_confidence_matched_plurals,
                        countedTotal, matchedCount, countedTotal);
            }

            return context.getResources().getQuantityString(
                    R.plurals.import_tools_macro_confidence_missing_plurals,
                    countedTotal, matchedCount, countedTotal,
                    String.join(", ", unmatchedIngredients));
        }
    }

    private static final Pattern DUAL_METRIC_PATTERN = Pattern.compile(
            "\\((\\d+(?:\\.\\d+)?)\\s*(g|gm|gms|gram|grams|kg|ml|l|litre|liter)\\)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SLASH_METRIC_PATTERN = Pattern.compile(
            "/\\s*(\\d+(?:\\.\\d+)?)\\s*(g|gm|gms|gram|grams|kg|ml|l)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_QTY_UNIT_PATTERN = Pattern.compile(
            "^\\s*(\\d+(?:\\s+\\d+/\\d+|/\\d+|\\.\\d+)?)\\s*([a-zA-Z]+(?:\\s+[a-zA-Z]+)?)?\\s*(.*)$");

    private static boolean containsDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) return true;
        }
        return false;
    }

    /** Linear-time group header detector (no regex backtracking). */
    private static boolean isGroupHeader(String text) {
        if (text == null) return false;
        String trimmed = text.trim();
        if (trimmed.length() < 5 || trimmed.length() > 45) return false;
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("for ")) return true;
        return trimmed.contains("के लिए") || trimmed.contains("केलिए");
    }

    private static final Map<String, Double> SPOKEN_NUMBERS;
    private static final Map<String, String> ALIASES;
    private static final Map<String, FoodProfile> FOOD_DB;
    private static final Set<String> NEGLIGIBLE_ITEMS;
    private static final List<String> MODIFIERS;

    static {
        Map<String, Double> nums = new LinkedHashMap<>();
        nums.put("paav kilo", 0.25);
        nums.put("aadha kilo", 0.5);
        nums.put("dedh", 1.5);
        nums.put("dhai", 2.5);
        nums.put("adhai", 2.5);
        nums.put("sawa", 1.25);
        nums.put("aadha", 0.5);
        nums.put("adha", 0.5);
        nums.put("paav", 0.25);
        nums.put("ek", 1.0);
        nums.put("do", 2.0);
        nums.put("teen", 3.0);
        nums.put("char", 4.0);
        nums.put("chaar", 4.0);
        nums.put("paanch", 5.0);
        nums.put("panch", 5.0);
        nums.put("quarter", 0.25);
        nums.put("one and a half", 1.5);
        nums.put("two and a half", 2.5);
        nums.put("half", 0.5);
        nums.put("one", 1.0);
        nums.put("two", 2.0);
        nums.put("three", 3.0);
        nums.put("four", 4.0);
        nums.put("five", 5.0);
        nums.put("six", 6.0);
        nums.put("seven", 7.0);
        nums.put("eight", 8.0);
        nums.put("nine", 9.0);
        nums.put("ten", 10.0);
        nums.put("twelve", 12.0);
        nums.put("a", 1.0);
        nums.put("an", 1.0);
        SPOKEN_NUMBERS = Collections.unmodifiableMap(nums);

        Map<String, FoodProfile> db = new LinkedHashMap<>();
        // Grains & flours
        addFood(db, "rice raw", 356, 7.1, 79, 0.7, 1.3, 5, 185, 0);
        addFood(db, "rice cooked", 130, 2.7, 28, 0.3, 0.4, 1, 158, 0);
        addFood(db, "poha", 346, 6.6, 77, 1.2, 1.8, 10, 75, 0);
        addFood(db, "whole wheat flour", 340, 13.2, 72, 2.5, 10.7, 2, 120, 0);
        addFood(db, "all purpose flour", 364, 10.3, 76, 1.0, 2.7, 2, 120, 0);
        addFood(db, "gram flour", 387, 22.4, 58, 6.7, 10.8, 64, 92, 0);
        addFood(db, "semolina", 360, 12.7, 73, 1.1, 3.9, 1, 167, 0);
        addFood(db, "oats", 389, 16.9, 66, 6.9, 10.6, 2, 85, 0);
        addFood(db, "roti", 297, 9.6, 56, 3.7, 6.5, 120, 0, 40);
        addFood(db, "bread", 265, 9.0, 49, 3.2, 2.7, 490, 0, 30);
        // Dals, beans, legumes
        addFood(db, "dal raw", 343, 22.0, 62, 1.5, 15.0, 12, 195, 0);
        addFood(db, "dal cooked", 116, 9.0, 20, 0.4, 7.9, 2, 198, 0);
        addFood(db, "chickpeas raw", 364, 19.0, 61, 6.0, 17.0, 24, 200, 0);
        addFood(db, "chickpeas cooked", 164, 8.9, 27, 2.6, 7.6, 7, 164, 0);
        addFood(db, "rajma cooked", 127, 8.7, 22.8, 0.5, 6.4, 2, 177, 0);
        addFood(db, "soy chunks", 345, 52.0, 33, 0.5, 13.0, 10, 65, 0);
        // Dairy & protein
        addFood(db, "paneer", 265, 18.3, 1.2, 20.8, 0.0, 22, 140, 0);
        addFood(db, "tofu", 76, 8.0, 1.9, 4.8, 0.3, 7, 125, 0);
        addFood(db, "milk", 61, 3.2, 4.8, 3.3, 0.0, 43, 244, 0);
        addFood(db, "curd", 61, 3.5, 4.7, 3.3, 0.0, 46, 245, 0);
        addFood(db, "greek yogurt", 97, 9.0, 3.6, 5.0, 0.0, 35, 245, 0);
        addFood(db, "cheese", 402, 25.0, 1.3, 33.0, 0.0, 621, 113, 20);
        addFood(db, "cream", 340, 2.1, 2.8, 36.0, 0.0, 38, 238, 0);
        addFood(db, "egg", 143, 12.6, 0.7, 9.5, 0.0, 142, 0, 50);
        addFood(db, "chicken raw", 120, 22.5, 0.0, 2.6, 0.0, 65, 140, 0);
        addFood(db, "chicken cooked", 165, 31.0, 0.0, 3.6, 0.0, 74, 140, 0);
        addFood(db, "fish", 136, 20.0, 0.0, 6.0, 0.0, 60, 150, 120);
        addFood(db, "whey protein", 390, 78.0, 8.0, 5.0, 0.5, 180, 30, 30);
        // Fats & oils
        addFood(db, "ghee", 900, 0.0, 0.0, 99.5, 0.0, 0, 218, 0);
        addFood(db, "oil", 884, 0.0, 0.0, 100.0, 0.0, 0, 218, 0);
        addFood(db, "butter", 717, 0.9, 0.1, 81.0, 0.0, 11, 227, 0);
        // Vegetables
        addFood(db, "onion", 40, 1.1, 9.3, 0.1, 1.7, 4, 160, 110);
        addFood(db, "tomato", 18, 0.9, 3.9, 0.2, 1.2, 5, 180, 100);
        addFood(db, "potato", 77, 2.0, 17.5, 0.1, 2.2, 6, 150, 150);
        addFood(db, "spinach", 23, 2.9, 3.6, 0.4, 2.2, 79, 30, 0);
        addFood(db, "cauliflower", 25, 1.9, 5.0, 0.3, 2.0, 30, 107, 0);
        addFood(db, "cabbage", 25, 1.3, 5.8, 0.1, 2.5, 18, 89, 0);
        addFood(db, "carrot", 41, 0.9, 9.6, 0.2, 2.8, 69, 128, 61);
        addFood(db, "peas", 81, 5.4, 14.5, 0.4, 5.7, 5, 145, 0);
        addFood(db, "capsicum", 26, 0.9, 6.0, 0.2, 1.7, 3, 149, 119);
        addFood(db, "brinjal", 25, 1.0, 5.9, 0.2, 3.0, 2, 82, 250);
        addFood(db, "okra", 33, 1.9, 7.5, 0.2, 3.2, 7, 100, 12);
        addFood(db, "mushroom", 22, 3.1, 3.3, 0.3, 1.0, 5, 70, 18);
        addFood(db, "garlic", 149, 6.4, 33.1, 0.5, 2.1, 17, 136, 4);
        addFood(db, "ginger", 80, 1.8, 17.8, 0.8, 2.0, 13, 96, 15);
        addFood(db, "green chili", 40, 2.0, 9.0, 0.2, 1.5, 7, 80, 5);
        addFood(db, "coriander", 23, 2.1, 3.7, 0.5, 2.8, 46, 16, 0);
        addFood(db, "lemon", 29, 1.1, 9.3, 0.3, 2.8, 2, 240, 58);
        // Sweeteners, nuts, seeds
        addFood(db, "sugar", 387, 0.0, 100.0, 0.0, 0.0, 1, 200, 0);
        addFood(db, "jaggery", 383, 0.4, 98.0, 0.1, 0.0, 30, 190, 0);
        addFood(db, "honey", 304, 0.3, 82.0, 0.0, 0.2, 4, 340, 0);
        addFood(db, "peanuts", 567, 25.8, 16.1, 49.2, 8.5, 18, 146, 0);
        addFood(db, "cashew", 553, 18.2, 30.2, 43.9, 3.3, 12, 137, 0);
        addFood(db, "almond", 579, 21.2, 21.6, 49.9, 12.5, 1, 143, 1.2);
        addFood(db, "coconut", 354, 3.3, 15.2, 33.5, 9.0, 20, 80, 0);
        addFood(db, "water", 0, 0, 0, 0, 0, 0, 240, 0);
        FOOD_DB = Collections.unmodifiableMap(db);

        Map<String, String> aliases = new HashMap<>();
        aliases.put("dhaniya", "coriander");
        aliases.put("cilantro", "coriander");
        aliases.put("coriander leaves", "coriander");
        aliases.put("dahi", "curd");
        aliases.put("yogurt", "curd");
        aliases.put("yoghurt", "curd");
        aliases.put("besan", "gram flour");
        aliases.put("atta", "whole wheat flour");
        aliases.put("wheat flour", "whole wheat flour");
        aliases.put("maida", "all purpose flour");
        aliases.put("flour", "all purpose flour");
        aliases.put("sooji", "semolina");
        aliases.put("suji", "semolina");
        aliases.put("rava", "semolina");
        aliases.put("chawal", "rice raw");
        aliases.put("basmati rice", "rice raw");
        aliases.put("cooked rice", "rice cooked");
        aliases.put("boiled rice", "rice cooked");
        aliases.put("chana", "chickpeas cooked");
        aliases.put("chole", "chickpeas cooked");
        aliases.put("dry dal", "dal raw");
        aliases.put("moong dal", "dal raw");
        aliases.put("toor dal", "dal raw");
        aliases.put("masoor dal", "dal raw");
        aliases.put("urad dal", "dal raw");
        aliases.put("boiled dal", "dal cooked");
        aliases.put("cooked dal", "dal cooked");
        aliases.put("baingan", "brinjal");
        aliases.put("eggplant", "brinjal");
        aliases.put("aubergine", "brinjal");
        aliases.put("bhindi", "okra");
        aliases.put("palak", "spinach");
        aliases.put("aloo", "potato");
        aliases.put("pyaz", "onion");
        aliases.put("tamatar", "tomato");
        aliases.put("matar", "peas");
        aliases.put("gajar", "carrot");
        aliases.put("gobhi", "cauliflower");
        aliases.put("shimla mirch", "capsicum");
        aliases.put("bell pepper", "capsicum");
        aliases.put("adrak", "ginger");
        aliases.put("lahsun", "garlic");
        aliases.put("mirch", "green chili");
        aliases.put("hari mirch", "green chili");
        aliases.put("gur", "jaggery");
        aliases.put("gud", "jaggery");
        aliases.put("cheeni", "sugar");
        aliases.put("shakkar", "sugar");
        aliases.put("clarified butter", "ghee");
        aliases.put("desi ghee", "ghee");
        aliases.put("olive oil", "oil");
        aliases.put("vegetable oil", "oil");
        aliases.put("mustard oil", "oil");
        aliases.put("coconut oil", "oil");
        aliases.put("sunflower oil", "oil");
        aliases.put("tel", "oil");
        aliases.put("doodh", "milk");
        aliases.put("makhan", "butter");
        aliases.put("kaju", "cashew");
        aliases.put("badam", "almond");
        aliases.put("moongfali", "peanuts");
        aliases.put("nariyal", "coconut");
        aliases.put("anda", "egg");
        aliases.put("eggs", "egg");
        aliases.put("raw chicken", "chicken raw");
        aliases.put("chicken breast", "chicken raw");
        aliases.put("cooked chicken", "chicken cooked");
        aliases.put("grilled chicken", "chicken cooked");
        aliases.put("cottage cheese", "paneer");
        aliases.put("soya chunks", "soy chunks");
        aliases.put("nimbu", "lemon");
        aliases.put("lime", "lemon");
        aliases.put("chapati", "roti");
        aliases.put("whey", "whey protein");
        aliases.put("paani", "water");
        ALIASES = Collections.unmodifiableMap(aliases);

        NEGLIGIBLE_ITEMS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
                "water", "paani", "salt", "namak", "ice", "bay leaf", "bay leaves", "tej patta",
                "curry leaves", "kari patta", "turmeric", "haldi", "black pepper", "pepper",
                "cumin seeds", "jeera", "mustard seeds", "rai", "cinnamon", "dalchini",
                "cardamom", "elaichi", "cloves", "laung", "asafoetida", "hing",
                "garam masala", "chilli powder", "red chili powder", "kasuri methi",
                "kashmiri mirch", "food color", "food colour", "saffron", "kesar",
                "baking soda", "baking powder", "oregano", "thyme", "rosemary", "chaat masala"
        )));

        MODIFIERS = Arrays.asList(
                "finely chopped", "roughly chopped", "freshly ground", "grated", "chopped",
                "diced", "sliced", "minced", "crushed", "peeled", "soaked", "roasted",
                "dry roasted", "boiled", "blanched", "mashed", "shredded", "melted",
                "softened", "fresh", "dried", "organic", "homemade", "low fat", "full cream",
                "large", "medium", "small", "whole", "cubed", "julienned", "for garnish",
                "to taste", "optional", "as needed", "as required"
        );
    }

    private OfflineMacroEstimator() {
    }

    private static void addFood(Map<String, FoodProfile> db, String name,
                                double kcal, double p, double c, double f,
                                double fiber, double sodium, double perCup, double perPiece) {
        db.put(name, new FoodProfile(name, kcal, p, c, f, fiber, sodium, perCup, perPiece));
    }

    /** Converts English, Hindi, and Hinglish spoken quantity words to numeric prefix. */
    public static String normalizeSpokenQuantities(String line) {
        if (line == null || line.trim().isEmpty()) return "";
        String trimmed = RecipeScalerUtil.replaceVulgarFractions(line.trim());
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Double> entry : SPOKEN_NUMBERS.entrySet()) {
            String phrase = entry.getKey();
            if (lower.startsWith(phrase + " ")) {
                String rest = trimmed.substring(phrase.length()).trim();
                double value = entry.getValue();
                String numStr = (value == Math.floor(value))
                        ? String.valueOf((int) value)
                        : String.valueOf(value);
                return numStr + " " + rest;
            }
        }
        return trimmed;
    }

    /** Strips preparation modifiers and punctuation to isolate the canonical ingredient name. */
    public static String stripModifiers(String rawName) {
        if (rawName == null) return "";
        String cleaned = rawName.toLowerCase(Locale.ROOT)
                .replaceAll("\\([^)]*\\)", " ")
                .replaceAll("[,;:]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        for (String mod : MODIFIERS) {
            cleaned = cleaned.replaceAll("\\b" + Pattern.quote(mod) + "\\b", " ");
        }
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    /** Maps regional aliases and raw/cooked wording to a canonical FoodProfile. */
    public static FoodProfile findFoodProfile(String ingredientName) {
        String rawLower = ingredientName == null ? "" : ingredientName.toLowerCase(Locale.ROOT);
        boolean mentionsCooked = rawLower.contains("cooked") || rawLower.contains("boiled");
        boolean mentionsRaw = rawLower.contains("raw") || rawLower.contains("dry");

        String cleaned = stripModifiers(ingredientName);
        if (cleaned.isEmpty()) return null;

        if (mentionsCooked && cleaned.contains("rice")) return FOOD_DB.get("rice cooked");
        if (mentionsRaw && cleaned.contains("rice")) return FOOD_DB.get("rice raw");
        if (mentionsCooked && cleaned.contains("dal")) return FOOD_DB.get("dal cooked");
        if (mentionsCooked && cleaned.contains("chicken")) return FOOD_DB.get("chicken cooked");
        if (mentionsRaw && cleaned.contains("chicken")) return FOOD_DB.get("chicken raw");

        if (FOOD_DB.containsKey(cleaned)) return FOOD_DB.get(cleaned);
        String alias = ALIASES.get(cleaned);
        if (alias != null && FOOD_DB.containsKey(alias)) return FOOD_DB.get(alias);

        // Substring match against aliases and DB keys (preferring longest match).
        String bestKey = null;
        for (String key : ALIASES.keySet()) {
            if (cleaned.contains(key) && (bestKey == null || key.length() > bestKey.length())) {
                bestKey = key;
            }
        }
        if (bestKey != null) {
            return FOOD_DB.get(ALIASES.get(bestKey));
        }
        for (String key : FOOD_DB.keySet()) {
            if (cleaned.contains(key) && (bestKey == null || key.length() > bestKey.length())) {
                bestKey = key;
            }
        }
        return bestKey != null ? FOOD_DB.get(bestKey) : null;
    }

    public static boolean isNegligibleIngredient(String name) {
        String cleaned = stripModifiers(name);
        if (cleaned.isEmpty()) return true;
        if (NEGLIGIBLE_ITEMS.contains(cleaned)) return true;
        for (String item : NEGLIGIBLE_ITEMS) {
            if (cleaned.equals(item) || cleaned.startsWith(item + " ") || cleaned.endsWith(" " + item)) {
                return true;
            }
        }
        return false;
    }

    /** Estimates grams for an ingredient line using explicit metric weight, Indian units, and density. */
    static double estimateGrams(double quantity, String unit, String rawLine, FoodProfile profile) {
        // Prefer explicit dual metric units like "1 cup (200g) rice" or "2 tbsp / 30 ml oil".
        Matcher dual = DUAL_METRIC_PATTERN.matcher(rawLine);
        if (dual.find()) {
            return toGramsFromMetric(parseDoubleSafe(dual.group(1)), dual.group(2));
        }
        Matcher slash = SLASH_METRIC_PATTERN.matcher(rawLine);
        if (slash.find()) {
            return toGramsFromMetric(parseDoubleSafe(slash.group(1)), slash.group(2));
        }

        double q = quantity > 0 ? quantity : 1.0;
        String u = unit == null ? "" : unit.trim().toLowerCase(Locale.ROOT);
        double cupWeight = (profile != null && profile.gramsPerCup > 0) ? profile.gramsPerCup : 240.0;

        switch (u) {
            case "g": case "gm": case "gms": case "gram": case "grams":
                return q;
            case "kg": case "kgs": case "kilo":
                return q * 1000.0;
            case "ml":
                return q;
            case "l": case "litre": case "liter":
                return q * 1000.0;
            case "oz": case "ounce": case "ounces":
                return q * 28.35;
            case "lb": case "lbs": case "pound": case "pounds":
                return q * 453.6;
            case "tola":
                return q * 11.66;
            case "pav":
                return q * 250.0;
            case "cup": case "cups":
                return q * cupWeight;
            case "katori":
                return q * cupWeight * 0.625; // ~150ml Indian katori
            case "small katori":
                return q * cupWeight * 0.42;  // ~100ml small katori
            case "bowl":
                return q * cupWeight;         // ~240ml bowl
            case "glass":
                return q * 250.0;
            case "tbsp": case "tbsps": case "tablespoon": case "tablespoons":
            case "bada chammach":
                return q * (cupWeight / 16.0);
            case "tsp": case "tsps": case "teaspoon": case "teaspoons":
            case "chammach": case "chhota chammach":
                return q * (cupWeight / 48.0);
            case "mutthi": case "handful":
                return q * 30.0;
            case "pinch":
                return q * 0.35;
            case "clove": case "cloves":
                return q * 4.0;
            case "sprig": case "sprigs":
                return q * 2.0;
            case "inch":
                return q * 10.0;
            default:
                if (profile != null && profile.gramsPerPiece > 0) {
                    return q * profile.gramsPerPiece;
                }
                return q * 100.0;
        }
    }

    private static double toGramsFromMetric(double value, String unit) {
        String u = unit == null ? "" : unit.toLowerCase(Locale.ROOT);
        if (u.startsWith("kg") || u.equals("l") || u.startsWith("lit")) {
            return value * 1000.0;
        }
        return value;
    }

    /** Deduplicates repeated ingredient mentions (e.g., oil in marinade + oil in gravy). */
    public static List<String> mergeDuplicateIngredients(List<String> lines) {
        if (lines == null || lines.isEmpty()) return new ArrayList<>();
        Map<String, String> merged = new LinkedHashMap<>();
        for (String raw : lines) {
            if (raw == null || raw.trim().isEmpty()) continue;
            String trimmed = raw.trim();
            if (isGroupHeader(trimmed)) {
                merged.put("header_" + merged.size(), trimmed);
                continue;
            }
            String key = stripModifiers(normalizeSpokenQuantities(trimmed)
                    .replaceFirst("^\\d+(?:\\.\\d+|/\\d+)?\\s*[a-zA-Z]*\\s+", ""));
            if (key.isEmpty()) key = trimmed.toLowerCase(Locale.ROOT);
            if (!merged.containsKey(key)) {
                merged.put(key, trimmed);
            } else {
                String existing = merged.get(key);
                if (!existing.equalsIgnoreCase(trimmed)) {
                    merged.put(key, existing + " + " + trimmed);
                }
            }
        }
        return new ArrayList<>(merged.values());
    }

    /** Estimates per-serving macros and confidence across an ingredient block. */
    public static MacroEstimate estimate(
            String ingredientsText,
            String instructionsText,
            int servings,
            Map<String, CustomIngredientStore.CustomMacroEntry> customOverrides
    ) {
        int safeServings = Math.max(1, servings);
        List<IngredientRow> rows = new ArrayList<>();
        List<String> unmatched = new ArrayList<>();
        int matchedCount = 0;
        int countedTotal = 0;
        double totalCal = 0, totalPro = 0, totalCarb = 0, totalFat = 0, totalFiber = 0, totalSodium = 0;

        String currentGroup = "";
        if (ingredientsText != null) {
            for (String raw : ingredientsText.split("\\r?\\n")) {
                String trimmed = raw.trim().replaceFirst("^[•\\-*]+\\s*", "");
                if (trimmed.isEmpty()) continue;
                if (isGroupHeader(trimmed) && !containsDigit(trimmed)) {
                    currentGroup = trimmed.replaceAll(":$", "").trim();
                    continue;
                }
                String lower = trimmed.toLowerCase(Locale.ROOT);
                boolean deepFryOil = lower.contains("deep fry") || lower.contains("for frying");
                boolean optional = lower.contains("optional") || lower.contains("for garnish")
                        || lower.contains("to taste");

                String normalized = normalizeSpokenQuantities(trimmed);
                Matcher m = LEADING_QTY_UNIT_PATTERN.matcher(normalized);
                double qty = 1.0;
                String unit = "";
                String namePart = normalized;
                if (m.matches()) {
                    Double parsed = RecipeScalerUtil.parseQuantity(m.group(1));
                    if (parsed != null) qty = parsed;
                    String possibleUnit = m.group(2) != null ? m.group(2).trim().toLowerCase(Locale.ROOT) : "";
                    String rest = m.group(3) != null ? m.group(3).trim() : "";
                    if (isKnownUnit(possibleUnit)) {
                        unit = possibleUnit;
                        namePart = rest.isEmpty() ? possibleUnit : rest;
                    } else if (possibleUnit.contains(" ")) {
                        int sp = possibleUnit.indexOf(' ');
                        String firstWord = possibleUnit.substring(0, sp);
                        String afterFirst = possibleUnit.substring(sp + 1);
                        if (isKnownUnit(firstWord)) {
                            unit = firstWord;
                            namePart = (afterFirst + " " + rest).trim();
                        } else {
                            namePart = (possibleUnit + " " + rest).trim();
                        }
                    } else {
                        namePart = (possibleUnit + " " + rest).trim();
                    }
                }

                // Handle deep frying oil safely: estimate modest absorbed oil (~12g) instead of 5000 kcal.
                if (deepFryOil && lower.contains("oil")) {
                    double absorbedG = 12.0;
                    double cal = absorbedG * 8.84;
                    double fat = absorbedG;
                    rows.add(new IngredientRow(trimmed, currentGroup, "oil (absorbed)",
                            absorbedG, "g", absorbedG, cal, 0, 0, fat, 0, 0,
                            true, false, true, "Absorbed estimate for frying"));
                    matchedCount++;
                    countedTotal++;
                    totalCal += cal;
                    totalFat += fat;
                    continue;
                }

                String cleanedName = stripModifiers(namePart);
                if (isNegligibleIngredient(cleanedName)) {
                    rows.add(new IngredientRow(trimmed, currentGroup, cleanedName,
                            qty, unit, 0, 0, 0, 0, 0, 0, 0,
                            true, true, false, "Negligible calories"));
                    continue;
                }

                countedTotal++;
                CustomIngredientStore.CustomMacroEntry custom = findCustom(cleanedName, customOverrides);
                FoodProfile profile = custom != null
                        ? new FoodProfile(custom.name, custom.caloriesPer100g,
                        custom.proteinPer100g, custom.carbsPer100g, custom.fatsPer100g,
                        custom.fiberPer100g, custom.sodiumMgPer100g, 200, 100)
                        : findFoodProfile(namePart);

                if (profile == null) {
                    unmatched.add(cleanedName.isEmpty() ? trimmed : cleanedName);
                    rows.add(new IngredientRow(trimmed, currentGroup, cleanedName,
                            qty, unit, 0, 0, 0, 0, 0, 0, 0,
                            false, false, false, "Unmatched ingredient"));
                    continue;
                }

                double grams = estimateGrams(qty, unit, trimmed, profile);
                double factor = grams / 100.0;
                double cal = profile.kcalPer100g * factor;
                double pro = profile.proteinPer100g * factor;
                double carb = profile.carbsPer100g * factor;
                double fat = profile.fatsPer100g * factor;
                double fiber = profile.fiberPer100g * factor;
                double sodium = profile.sodiumMgPer100g * factor;
                boolean include = !optional;
                rows.add(new IngredientRow(trimmed, currentGroup, profile.canonicalName,
                        qty, unit, grams, cal, pro, carb, fat, fiber, sodium,
                        true, false, include,
                        custom != null ? "Custom override" : (optional ? "Optional (excluded)" : "")));
                matchedCount++;
                if (include) {
                    totalCal += cal;
                    totalPro += pro;
                    totalCarb += carb;
                    totalFat += fat;
                    totalFiber += fiber;
                    totalSodium += sodium;
                }
            }
        }

        // Cooking method adjustment (modest fat/calorie adjustment for frying methods).
        String methodNote = "";
        if (instructionsText != null) {
            String lowerInst = instructionsText.toLowerCase(Locale.ROOT);
            if (lowerInst.contains("deep fry") || lowerInst.contains("deep-fry")) {
                totalCal *= 1.10;
                totalFat += 5.0 * safeServings;
                methodNote = "Adjusted for deep frying";
            } else if (lowerInst.contains("shallow fry") || lowerInst.contains("tadka")) {
                methodNote = "Includes tempering/shallow fry";
            } else if (lowerInst.contains("air fry")) {
                methodNote = "Air fried";
            } else if (lowerInst.contains("steam")) {
                methodNote = "Steamed";
            }
        }

        return new MacroEstimate(
                rows, safeServings,
                totalCal / safeServings,
                totalPro / safeServings,
                totalCarb / safeServings,
                totalFat / safeServings,
                totalFiber / safeServings,
                totalSodium / safeServings,
                matchedCount, countedTotal, unmatched, methodNote
        );
    }

    private static CustomIngredientStore.CustomMacroEntry findCustom(
            String cleanedName,
            Map<String, CustomIngredientStore.CustomMacroEntry> overrides) {
        if (overrides == null || overrides.isEmpty() || cleanedName.isEmpty()) return null;
        String key = CustomIngredientStore.normalizeKey(cleanedName);
        if (overrides.containsKey(key)) return overrides.get(key);
        for (Map.Entry<String, CustomIngredientStore.CustomMacroEntry> e : overrides.entrySet()) {
            if (key.contains(e.getKey()) || e.getKey().contains(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private static boolean isKnownUnit(String token) {
        if (token == null || token.isEmpty()) return false;
        switch (token) {
            case "g": case "gm": case "gms": case "gram": case "grams":
            case "kg": case "kgs": case "kilo": case "ml": case "l":
            case "litre": case "liter": case "oz": case "ounce": case "ounces":
            case "lb": case "lbs": case "pound": case "pounds":
            case "cup": case "cups": case "katori": case "small katori":
            case "bowl": case "glass": case "tbsp": case "tbsps":
            case "tablespoon": case "tablespoons": case "tsp": case "tsps":
            case "teaspoon": case "teaspoons": case "chammach":
            case "bada chammach": case "chhota chammach":
            case "mutthi": case "handful": case "pinch": case "clove":
            case "cloves": case "sprig": case "sprigs": case "inch":
            case "tola": case "pav":
                return true;
            default:
                return false;
        }
    }

    private static double parseDoubleSafe(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }
}
