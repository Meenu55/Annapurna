// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline pantry, unit calibration, nutrition validation, canonical ingredient
 * alias graph, macro gap filler, monthly insights digest, and recipe family
 * clustering engine.
 */
public final class SmartPantryAndNutritionBrainUtil {

    private static final String PREFS_UNITS = "annapurna_smart_units";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final Set<String> PINCH_STAPLES = new HashSet<>(Arrays.asList(
            "salt", "turmeric", "haldi", "cumin", "jeera", "mustard", "hing",
            "asafoetida", "curry leaves", "bay leaf", "cinnamon", "clove",
            "cardamom", "pepper", "chili powder", "garam masala", "water", "ice"
    ));

    private static final List<String[]> ALIAS_GROUPS = Arrays.asList(
            new String[]{"coriander", "cilantro", "dhania", "kothimbir", "hara dhania", "coriander leaves"},
            new String[]{"turmeric", "haldi", "manjal"},
            new String[]{"cumin", "jeera", "jeerakam"},
            new String[]{"chickpea", "chickpeas", "chana", "chole", "chhole", "kabuli chana"},
            new String[]{"okra", "bhindi", "ladyfinger", "ladies finger", "vendakkai"},
            new String[]{"eggplant", "brinjal", "baingan", "aubergine", "vangi"},
            new String[]{"curd", "yogurt", "yoghurt", "dahi", "thayir"},
            new String[]{"bottle gourd", "lauki", "doodhi", "ghiya", "sorakaya"},
            new String[]{"gram flour", "besan", "chickpea flour"},
            new String[]{"fenugreek", "methi", "kasuri methi"},
            new String[]{"asafoetida", "hing", "perungayam"},
            new String[]{"spinach", "palak", "pasalai"},
            new String[]{"potato", "potatoes", "aloo", "batata"},
            new String[]{"onion", "onions", "pyaz", "kanda"},
            new String[]{"cauliflower", "gobhi", "gobi", "phool gobhi"},
            new String[]{"paneer", "cottage cheese"},
            new String[]{"pigeon pea", "toor dal", "arhar dal", "tuvar dal"},
            new String[]{"green chili", "green chilli", "hari mirch"},
            new String[]{"egg", "eggs", "anda"}
    );

    private static final Map<String, String> ALIAS_TO_CANONICAL = new HashMap<>();
    static {
        for (String[] group : ALIAS_GROUPS) {
            String canonical = group[0];
            for (String alias : group) {
                ALIAS_TO_CANONICAL.put(alias.toLowerCase(Locale.ROOT), canonical);
            }
        }
    }

    private SmartPantryAndNutritionBrainUtil() {
    }

    /** Confidence classification for post cooking pantry depletion. */
    public static final class DepletionSuggestion {
        public final String itemName;
        public final boolean likelyCountable;
        public final String confidenceLabel; // "HIGH_COUNTABLE" or "LOW_PINCH"

        public DepletionSuggestion(String itemName, boolean likelyCountable, String confidenceLabel) {
            this.itemName = itemName;
            this.likelyCountable = likelyCountable;
            this.confidenceLabel = confidenceLabel;
        }
    }

    public static List<DepletionSuggestion> classifyDepletionItems(@Nullable String ingredients) {
        if (ingredients == null || ingredients.trim().isEmpty()) return Collections.emptyList();
        List<DepletionSuggestion> out = new ArrayList<>();
        for (String raw : ingredients.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            String low = line.toLowerCase(Locale.ROOT);
            boolean pinch = low.contains("pinch") || low.contains("to taste");
            if (!pinch) {
                for (String staple : PINCH_STAPLES) {
                    if (low.contains(staple)) {
                        pinch = true;
                        break;
                    }
                }
            }
            out.add(new DepletionSuggestion(
                    line, !pinch, pinch ? "LOW_PINCH" : "HIGH_COUNTABLE"));
        }
        return out;
    }

    /** Upcoming meal plan stockout warning before cooking day. */
    public static final class StockoutWarning {
        public final String canonicalIngredient;
        public final String firstNeededDay;
        public final int mealCountNeeded;

        public StockoutWarning(String canonicalIngredient, String firstNeededDay, int mealCountNeeded) {
            this.canonicalIngredient = canonicalIngredient;
            this.firstNeededDay = firstNeededDay;
            this.mealCountNeeded = mealCountNeeded;
        }
    }

    public static List<StockoutWarning> predictStockouts(
            @Nullable List<MealPlanEntity> weekPlans,
            @Nullable Map<Integer, RecipeEntity> recipeMap,
            @Nullable List<PantryItemEntity> pantry) {
        if (weekPlans == null || weekPlans.isEmpty() || recipeMap == null) {
            return Collections.emptyList();
        }
        Set<String> stocked = new HashSet<>();
        if (pantry != null) {
            for (PantryItemEntity p : pantry) {
                if (p != null && p.isAvailable() && p.getName() != null) {
                    stocked.add(canonicalIngredientId(p.getName()));
                }
            }
        }
        Map<String, Integer> demandCount = new HashMap<>();
        Map<String, String> firstDay = new HashMap<>();
        for (MealPlanEntity plan : weekPlans) {
            if (plan == null) continue;
            RecipeEntity r = recipeMap.get(plan.getRecipeId());
            if (r == null || r.getIngredients() == null) continue;
            for (String line : r.getIngredients().split("\\r?\\n")) {
                if (line.trim().isEmpty()) continue;
                String id = canonicalIngredientId(line);
                if (PINCH_STAPLES.contains(id) || id.length() < 3) continue;
                if (!stocked.contains(id)) {
                    demandCount.put(id, demandCount.getOrDefault(id, 0) + 1);
                    if (!firstDay.containsKey(id)) {
                        firstDay.put(id, plan.getDayOfWeek() != null ? plan.getDayOfWeek() : "Upcoming");
                    }
                }
            }
        }
        List<StockoutWarning> warnings = new ArrayList<>();
        for (Map.Entry<String, Integer> e : demandCount.entrySet()) {
            warnings.add(new StockoutWarning(e.getKey(), firstDay.get(e.getKey()), e.getValue()));
        }
        Collections.sort(warnings, (a, b) -> Integer.compare(b.mealCountNeeded, a.mealCountNeeded));
        return warnings;
    }

    /** Persists household unit calibration (e.g. your own 150 ml katori or 12 g scoop). */
    public static void saveHouseholdMeasure(
            @NonNull Context context, @NonNull String unitKey, double gramsOrMl) {
        if (gramsOrMl <= 0.0) return;
        String key = unitKey.trim().toLowerCase(Locale.ROOT);
        context.getSharedPreferences(PREFS_UNITS, Context.MODE_PRIVATE)
                .edit()
                .putLong(key, Double.doubleToLongBits(gramsOrMl))
                .apply();
    }

    public static double getHouseholdMeasureMlOrGrams(
            @NonNull Context context, @NonNull String unitKey, double fallbackValue) {
        String key = unitKey.trim().toLowerCase(Locale.ROOT);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_UNITS, Context.MODE_PRIVATE);
        if (!prefs.contains(key)) return fallbackValue;
        return Double.longBitsToDouble(prefs.getLong(key, Double.doubleToLongBits(fallbackValue)));
    }

    public static double calibrateQuantity(
            @NonNull Context context, double count, @NonNull String unitKey, double fallbackPerUnit) {
        return Math.max(0.0, count) * getHouseholdMeasureMlOrGrams(context, unitKey, fallbackPerUnit);
    }

    /** Atwater macro energy cross check and outlier correction result. */
    public static final class AtwaterAudit {
        public final int statedCalories;
        public final int expectedCalories;
        public final boolean credible;
        public final String issueSummary;
        public final int suggestedCalories;

        public AtwaterAudit(int statedCalories, int expectedCalories, boolean credible,
                            String issueSummary, int suggestedCalories) {
            this.statedCalories = statedCalories;
            this.expectedCalories = expectedCalories;
            this.credible = credible;
            this.issueSummary = issueSummary;
            this.suggestedCalories = suggestedCalories;
        }
    }

    public static AtwaterAudit auditAtwaterEnergy(
            double statedCalories, double proteinG, double carbsG, double fatG) {
        int stated = (int) Math.round(Math.max(0.0, statedCalories));
        int expected = (int) Math.round(Math.max(0.0, proteinG * 4.0 + carbsG * 4.0 + fatG * 9.0));
        if (stated <= 0 && expected <= 0) {
            return new AtwaterAudit(0, 0, true, "No macros provided.", 0);
        }
        if (stated > 2500) {
            return new AtwaterAudit(stated, expected, false,
                    "Stated calories look far too high for a single serving (possible batch total or typo).",
                    expected > 0 && expected <= 1500 ? expected : Math.round(stated / 10f));
        }
        if (expected > 0 && stated > 0) {
            double diffRatio = Math.abs(stated - expected) / (double) expected;
            if (diffRatio > 0.25) {
                return new AtwaterAudit(stated, expected, false,
                        String.format(Locale.ROOT,
                                "Stated %d kcal differs from macro energy %d kcal by %.0f%%.",
                                stated, expected, diffRatio * 100.0),
                        expected);
            }
        }
        return new AtwaterAudit(stated, expected, true, "Macros and calories look consistent.",
                stated > 0 ? stated : expected);
    }

    /** Resolves spelling variants and Indian regional names to one canonical ID. */
    public static String canonicalIngredientId(@Nullable String rawLine) {
        if (rawLine == null || rawLine.trim().isEmpty()) return "";
        String low = rawLine.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> e : ALIAS_TO_CANONICAL.entrySet()) {
            if (low.contains(e.getKey())) {
                return e.getValue();
            }
        }
        String cleaned = low.replaceAll("^\\d+(?:[./]\\d+)?\\s*(cup|cups|tbsp|tsp|kg|g|gm|ml|l|pinch|clove|cloves|sprig|medium|large|small)?\\s*", "")
                .replaceAll(",.*$", "")
                .trim();
        return cleaned;
    }

    public static boolean areSameIngredient(@Nullable String a, @Nullable String b) {
        String ca = canonicalIngredientId(a);
        String cb = canonicalIngredientId(b);
        return !ca.isEmpty() && ca.equals(cb);
    }

    public static boolean containsCanonicalIngredient(@Nullable String text, @NonNull String canonicalId) {
        if (text == null || canonicalId.isEmpty()) return false;
        String target = canonicalIngredientId(canonicalId);
        for (String line : text.split("\\r?\\n")) {
            if (canonicalIngredientId(line).equals(target)) return true;
        }
        return text.toLowerCase(Locale.ROOT).contains(target);
    }

    /** Proposes quick 2 minute add ons to close daily protein, fiber, or calorie gaps. */
    public static List<String> findMacroGapFillers(
            int actualProtein, int targetProtein,
            int actualFiber, int targetFiber,
            int actualCalories, int targetCalories) {
        List<String> tips = new ArrayList<>();
        int protGap = targetProtein - actualProtein;
        int fiberGap = targetFiber - actualFiber;
        int calGap = targetCalories - actualCalories;
        if (protGap >= 10) {
            tips.add("Protein gap (~" + protGap + " g): add 2 boiled eggs, 150 g curd, 50 g roasted chana, or 1 bowl sprouts.");
        }
        if (fiberGap >= 6) {
            tips.add("Fiber gap (~" + fiberGap + " g): add a cucumber carrot salad, 1 guava or apple, or 1 tbsp flaxseeds.");
        }
        if (calGap >= 250 && protGap < 10) {
            tips.add("Energy gap (~" + calGap + " kcal): add a handful of almonds, peanut butter toast, or a glass of lassi.");
        }
        if (tips.isEmpty()) {
            tips.add("Daily macros are right on target.");
        }
        return tips;
    }

    /** Monthly private offline cooking habits digest. */
    public static final class InsightsDigest {
        public final String fastestWeeknightFavorite;
        public final String topCategory;
        public final int untouchedOver6MonthsCount;
        public final List<String> topRepeatedIngredients;

        public InsightsDigest(String fastestWeeknightFavorite, String topCategory,
                              int untouchedOver6MonthsCount, List<String> topRepeatedIngredients) {
            this.fastestWeeknightFavorite = fastestWeeknightFavorite;
            this.topCategory = topCategory;
            this.untouchedOver6MonthsCount = untouchedOver6MonthsCount;
            this.topRepeatedIngredients = topRepeatedIngredients;
        }
    }

    public static InsightsDigest buildMonthlyInsightsDigest(
            @Nullable List<RecipeEntity> vault, long nowMillis) {
        if (vault == null || vault.isEmpty()) {
            return new InsightsDigest("", "", 0, Collections.emptyList());
        }
        String fastestName = "";
        int fastestTime = Integer.MAX_VALUE;
        Map<String, Integer> catCounts = new HashMap<>();
        Map<String, Integer> ingCounts = new HashMap<>();
        int untouched = 0;
        long sixMonthsMs = 180L * DAY_MS;

        for (RecipeEntity r : vault) {
            if (r == null) continue;
            int total = r.getPrepTimeMinutes() + r.getCookTimeMinutes();
            if (total > 0 && total <= 30 && r.getCookCount() > 0 && total < fastestTime) {
                fastestTime = total;
                fastestName = r.getName();
            }
            String cat = r.getCategory() != null ? r.getCategory() : "General";
            catCounts.put(cat, catCounts.getOrDefault(cat, 0) + Math.max(1, r.getCookCount()));
            if (r.getLastCookedAtMillis() == 0L || (nowMillis - r.getLastCookedAtMillis()) > sixMonthsMs) {
                untouched++;
            }
            if (r.getIngredients() != null) {
                Set<String> seenInRecipe = new HashSet<>();
                for (String line : r.getIngredients().split("\\r?\\n")) {
                    String id = canonicalIngredientId(line);
                    if (id.length() >= 3 && !PINCH_STAPLES.contains(id) && seenInRecipe.add(id)) {
                        ingCounts.put(id, ingCounts.getOrDefault(id, 0) + 1);
                    }
                }
            }
        }
        String topCat = "";
        int bestCat = -1;
        for (Map.Entry<String, Integer> e : catCounts.entrySet()) {
            if (e.getValue() > bestCat) {
                bestCat = e.getValue();
                topCat = e.getKey();
            }
        }
        List<Map.Entry<String, Integer>> sortedIng = new ArrayList<>(ingCounts.entrySet());
        Collections.sort(sortedIng, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
        List<String> topIngs = new ArrayList<>();
        for (int i = 0; i < Math.min(5, sortedIng.size()); i++) {
            topIngs.add(sortedIng.get(i).getKey());
        }
        return new InsightsDigest(fastestName, topCat, untouched, topIngs);
    }

    /** Group of closely related recipe variants in the user's vault. */
    public static final class RecipeFamily {
        public final String familyLabel;
        public final List<RecipeEntity> members;

        public RecipeFamily(String familyLabel, List<RecipeEntity> members) {
            this.familyLabel = familyLabel;
            this.members = members;
        }
    }

    public static List<RecipeFamily> clusterRecipeFamilies(@Nullable List<RecipeEntity> vault) {
        if (vault == null || vault.size() < 2) return Collections.emptyList();
        boolean[] visited = new boolean[vault.size()];
        List<RecipeFamily> families = new ArrayList<>();

        for (int i = 0; i < vault.size(); i++) {
            if (visited[i] || vault.get(i) == null) continue;
            RecipeEntity anchor = vault.get(i);
            Set<String> anchorTokens = titleTokens(anchor.getName());
            if (anchorTokens.isEmpty()) continue;

            List<RecipeEntity> group = new ArrayList<>();
            group.add(anchor);
            visited[i] = true;
            for (int j = i + 1; j < vault.size(); j++) {
                if (visited[j] || vault.get(j) == null) continue;
                Set<String> other = titleTokens(vault.get(j).getName());
                if (jaccard(anchorTokens, other) >= 0.4) {
                    group.add(vault.get(j));
                    visited[j] = true;
                }
            }
            if (group.size() >= 2) {
                Collections.sort(group, Comparator.comparingInt(
                        r -> r.getPrepTimeMinutes() + r.getCookTimeMinutes()));
                families.add(new RecipeFamily(anchor.getName(), group));
            }
        }
        return families;
    }

    private static Set<String> titleTokens(@Nullable String title) {
        Set<String> tokens = new HashSet<>();
        if (title == null) return tokens;
        Set<String> stop = new HashSet<>(Arrays.asList(
                "the", "and", "with", "home", "style", "classic", "quick", "easy",
                "mom", "moms", "dadi", "dadis", "nani", "nanis", "instant", "pot", "restaurant"
        ));
        for (String w : title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+")) {
            if (w.length() >= 3 && !stop.contains(w)) tokens.add(w);
        }
        return tokens;
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int inter = 0;
        for (String s : a) {
            if (b.contains(s)) inter++;
        }
        int union = a.size() + b.size() - inter;
        return union == 0 ? 0.0 : inter / (double) union;
    }
}
