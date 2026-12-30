// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline meal planning and pantry intelligence engine covering macro budget auto fill,
 * zero decision weekly menu generation, protein diversity auditing, festival/fasting modes,
 * carryover planning, overnight prep reminders, pantry health turnover scoring, package
 * size optimization, pantry aware substitute ranking, and shopping day reorder lead time.
 */
public final class SmartMealPlanningAndPantryEngine {

    private static final String PREFS_PANTRY_HEALTH = "annapurna_pantry_health";
    private static final String KEY_USED_COUNT = "used_count";
    private static final String KEY_WASTED_COUNT = "wasted_count";
    private static final String KEY_WASTED_PREFIX = "wasted_item_";

    private static final List<String> DAYS = Arrays.asList(
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    );

    private static final List<String> NON_VEG_CUES = Arrays.asList(
            "chicken", "mutton", "fish", "prawn", "shrimp", "egg", "omelette", "bhurji egg", "beef", "pork"
    );

    private static final List<String> ROOT_VEG_CUES = Arrays.asList(
            "onion", "garlic", "potato", "aloo", "ginger", "carrot", "radish", "turnip", "beetroot"
    );

    private static final List<String> BATCH_FRIENDLY_CUES = Arrays.asList(
            "rajma", "chole", "chana", "dal", "sambar", "biryani", "curry", "gravy", "sauce", "khichdi", "kadhi"
    );

    private SmartMealPlanningAndPantryEngine() {
    }

    // ------------------------------------------------------------------
    // #7 Macro Budget Auto Filler (Gap Solver)
    // ------------------------------------------------------------------

    public static final class MacroAutoFillCandidate {
        public final RecipeEntity recipe;
        public final int calories;
        public final int protein;
        public final int fiber;
        public final String fitReason;

        public MacroAutoFillCandidate(
                @NonNull RecipeEntity recipe,
                int calories,
                int protein,
                int fiber,
                @NonNull String fitReason) {
            this.recipe = recipe;
            this.calories = calories;
            this.protein = protein;
            this.fiber = fiber;
            this.fitReason = fitReason;
        }
    }

    @NonNull
    public static List<MacroAutoFillCandidate> findMacroBudgetAutoFill(
            @Nullable List<RecipeEntity> vault,
            int remainingCalories,
            int remainingProtein,
            int remainingFiber,
            int maxResults) {
        List<MacroAutoFillCandidate> out = new ArrayList<>();
        if (vault == null || vault.isEmpty() || maxResults <= 0) return out;
        int calBudget = Math.max(100, remainingCalories);
        int protGap = Math.max(0, remainingProtein);
        int fibGap = Math.max(0, remainingFiber);

        List<MacroAutoFillCandidate> scored = new ArrayList<>();
        Map<Integer, Double> scores = new HashMap<>();

        for (RecipeEntity r : vault) {
            if (r == null) continue;
            int kcal = parseIntMetric(r.getCalories());
            int prot = parseIntMetric(r.getProtein());
            int fib = parseIntMetric(r.getFiber());
            if (kcal <= 0) continue;

            double calDiff = Math.abs(kcal - calBudget) / (double) calBudget;
            double overPenalty = kcal > calBudget ? 0.55 : 0.0;
            double protScore = protGap > 0 ? Math.min(1.0, prot / (double) protGap) : 0.5;
            double fibScore = fibGap > 0 ? Math.min(1.0, fib / (double) fibGap) : 0.5;
            double fitness = (protScore * 0.45) + (fibScore * 0.25) - (calDiff * 0.6) - overPenalty;

            String reason = String.format(Locale.ROOT,
                    "%d kcal, %dg protein, %dg fiber (%s target)",
                    kcal, prot, fib, kcal <= calBudget ? "fits" : "slightly above");
            scored.add(new MacroAutoFillCandidate(r, kcal, prot, fib, reason));
            scores.put(System.identityHashCode(r), fitness);
        }

        Collections.sort(scored, (a, b) -> Double.compare(
                valueOrDefault(scores, System.identityHashCode(b)),
                valueOrDefault(scores, System.identityHashCode(a))));
        for (int i = 0; i < Math.min(maxResults, scored.size()); i++) {
            out.add(scored.get(i));
        }
        return out;
    }

    // ------------------------------------------------------------------
    // #8 Zero Decision Week Generator (Constraint Solver)
    // ------------------------------------------------------------------

    public static final class WeekConstraints {
        public final Set<String> vegetarianDays;
        public final int maxWeeknightMinutes;
        public final int minDailyProteinGrams;
        public final boolean prioritizeExpiringPantry;

        public WeekConstraints(
                @Nullable Set<String> vegetarianDays,
                int maxWeeknightMinutes,
                int minDailyProteinGrams,
                boolean prioritizeExpiringPantry) {
            this.vegetarianDays = vegetarianDays == null ? Collections.emptySet() : vegetarianDays;
            this.maxWeeknightMinutes = Math.max(15, maxWeeknightMinutes);
            this.minDailyProteinGrams = Math.max(0, minDailyProteinGrams);
            this.prioritizeExpiringPantry = prioritizeExpiringPantry;
        }
    }

    @NonNull
    public static List<MealPlanEntity> generateZeroDecisionWeek(
            @Nullable List<RecipeEntity> vault,
            @Nullable List<PantryItemEntity> pantry,
            @NonNull WeekConstraints constraints,
            long nowMillis) {
        List<MealPlanEntity> plan = new ArrayList<>();
        if (vault == null || vault.isEmpty()) return plan;

        Set<String> expiringTokens = new HashSet<>();
        if (constraints.prioritizeExpiringPantry && pantry != null) {
            long soon = nowMillis + (5L * 24L * 60L * 60L * 1000L);
            for (PantryItemEntity item : pantry) {
                if (item != null && item.isAvailable() && item.getExpiryDateMillis() != null
                        && item.getExpiryDateMillis() <= soon) {
                    expiringTokens.add(safeLower(item.getName()));
                }
            }
        }

        Set<Integer> usedRecently = new HashSet<>();
        String lastCategory = "";
        for (int d = 0; d < DAYS.size(); d++) {
            String day = DAYS.get(d);
            boolean vegOnly = constraints.vegetarianDays.contains(day);
            boolean isWeeknight = d < 5;

            RecipeEntity lunch = pickBestForSlot(
                    vault, vegOnly, isWeeknight, constraints.maxWeeknightMinutes,
                    constraints.minDailyProteinGrams / 2, lastCategory, expiringTokens, usedRecently);
            if (lunch != null) {
                plan.add(new MealPlanEntity(day, "Lunch", lunch.getId(), safe(lunch.getName())));
                usedRecently.add(lunch.getId());
                lastCategory = safeLower(lunch.getCategory());
            }

            RecipeEntity dinner = pickBestForSlot(
                    vault, vegOnly, isWeeknight, constraints.maxWeeknightMinutes,
                    constraints.minDailyProteinGrams / 2, lastCategory, expiringTokens, usedRecently);
            if (dinner != null) {
                plan.add(new MealPlanEntity(day, "Dinner", dinner.getId(), safe(dinner.getName())));
                usedRecently.add(dinner.getId());
                lastCategory = safeLower(dinner.getCategory());
            }
            if (usedRecently.size() >= vault.size()) {
                usedRecently.clear();
            }
        }
        return plan;
    }

    @Nullable
    private static RecipeEntity pickBestForSlot(
            List<RecipeEntity> vault,
            boolean vegOnly,
            boolean isWeeknight,
            int maxWeeknightMinutes,
            int proteinGoal,
            String lastCategory,
            Set<String> expiringTokens,
            Set<Integer> usedRecently) {
        RecipeEntity best = null;
        int bestScore = Integer.MIN_VALUE;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            if (vegOnly && isLikelyNonVeg(r)) continue;
            int score = 0;
            String cat = safeLower(r.getCategory());
            String nameLower = safeLower(r.getName());
            if (isNonMainMeal(cat, nameLower)) {
                score -= 100;
            } else if (isMainMeal(cat)) {
                score += 35;
            }
            if (!usedRecently.contains(r.getId())) score += 40;
            int totalMins = Math.max(0, r.getPrepTimeMinutes()) + Math.max(0, r.getCookTimeMinutes());
            if (isWeeknight && totalMins > 0 && totalMins <= maxWeeknightMinutes) score += 20;
            if (proteinGoal > 0 && parseIntMetric(r.getProtein()) >= proteinGoal) score += 15;
            if (!lastCategory.isEmpty() && !cat.equals(lastCategory)) score += 12;
            String ing = safeLower(r.getIngredients());
            for (String exp : expiringTokens) {
                if (!exp.isEmpty() && ing.contains(exp)) {
                    score += 25;
                    break;
                }
            }
            if (r.isFavorite()) score += 8;
            if (score > bestScore) {
                bestScore = score;
                best = r;
            }
        }
        return best;
    }

    private static boolean isNonMainMeal(String cat, String nameLower) {
        return containsAny(cat, Arrays.asList("beverage", "drink", "sweet", "dessert", "side dish", "chutney", "raita", "snack", "condiment", "accompaniment"))
                || containsAny(nameLower, Arrays.asList("chutney", "raita", "papad", "ladoo", "haldi doodh", "chai", "coffee", "lassi", "shikanji", "chaas"));
    }

    private static boolean isMainMeal(String cat) {
        return containsAny(cat, Arrays.asList("main course", "curry", "dal", "rice", "sabzi", "dinner", "lunch", "biryani", "khichdi"));
    }

    // ------------------------------------------------------------------
    // #9 Protein Diversity and Completeness Checker
    // ------------------------------------------------------------------

    public static final class ProteinDiversityReport {
        public final Set<String> familiesCovered;
        public final int scoreOutOf100;
        public final List<String> pairingNotes;

        public ProteinDiversityReport(
                @NonNull Set<String> familiesCovered,
                int scoreOutOf100,
                @NonNull List<String> pairingNotes) {
            this.familiesCovered = familiesCovered;
            this.scoreOutOf100 = scoreOutOf100;
            this.pairingNotes = pairingNotes;
        }
    }

    @NonNull
    public static ProteinDiversityReport auditWeeklyProteinDiversity(
            @Nullable List<MealPlanEntity> plans,
            @Nullable Map<Integer, RecipeEntity> byId) {
        Set<String> families = new HashSet<>();
        List<String> notes = new ArrayList<>();
        boolean sawLegume = false;
        boolean sawGrain = false;

        if (plans != null && byId != null) {
            for (MealPlanEntity mp : plans) {
                if (mp == null) continue;
                RecipeEntity r = byId.get(mp.getRecipeId());
                if (r == null) continue;
                String blob = safeLower(r.getName()) + " " + safeLower(r.getIngredients());
                if (containsAny(blob, Arrays.asList("dal", "lentil", "rajma", "chole", "chana", "moong", "beans"))) {
                    families.add("Legumes");
                    sawLegume = true;
                }
                if (containsAny(blob, Arrays.asList("paneer", "curd", "yogurt", "milk", "cheese", "dahi"))) {
                    families.add("Dairy");
                }
                if (containsAny(blob, Arrays.asList("egg", "omelette", "anda"))) {
                    families.add("Eggs");
                }
                if (containsAny(blob, Arrays.asList("chicken", "mutton", "keema"))) {
                    families.add("Poultry/Meat");
                }
                if (containsAny(blob, Arrays.asList("fish", "prawn", "salmon", "rohu"))) {
                    families.add("Seafood");
                }
                if (containsAny(blob, Arrays.asList("tofu", "soya", "soy ", "edamame"))) {
                    families.add("Soy");
                }
                if (containsAny(blob, Arrays.asList("almond", "peanut", "walnut", "cashew", "sesame", "seed"))) {
                    families.add("Nuts/Seeds");
                }
                if (containsAny(blob, Arrays.asList("rice", "roti", "wheat", "millet", "ragi", "jowar", "oats", "quinoa"))) {
                    sawGrain = true;
                }
            }
        }

        if (sawLegume && !sawGrain) {
            notes.add("Legume dishes planned without pairing grains (rice, roti, or millet) for complete amino acids.");
        }
        if (families.size() <= 2) {
            notes.add("Rotate in one more protein source such as paneer, sprouts, tofu, eggs, or fish for variety.");
        }
        if (families.isEmpty()) {
            notes.add("No planned protein sources detected yet.");
        }
        int score = Math.min(100, families.size() * 20 + (sawLegume && sawGrain ? 10 : 0));
        return new ProteinDiversityReport(families, score, notes);
    }

    // ------------------------------------------------------------------
    // #10 Fasting and Festival Mode Menu Filter
    // ------------------------------------------------------------------

    public enum FestivalMode {
        EKADASHI,
        NAVRATRI_VRAT,
        JAIN,
        SATTVIK,
        RAMADAN_SUHOOR,
        RAMADAN_IFTAR
    }

    @NonNull
    public static List<RecipeEntity> filterRecipesForFestivalMode(
            @Nullable List<RecipeEntity> vault, @NonNull FestivalMode mode) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            String blob = safeLower(r.getName()) + " " + safeLower(r.getIngredients()) + " " + safeLower(r.getDietaryTags());
            switch (mode) {
                case JAIN:
                    if (WellnessNutritionAndGroceryUtil.auditDietaryTag(r, WellnessNutritionAndGroceryUtil.TAG_JAIN).passed
                            && !containsAny(blob, ROOT_VEG_CUES) && !isLikelyNonVeg(r)) {
                        out.add(r);
                    }
                    break;
                case SATTVIK:
                    if (WellnessNutritionAndGroceryUtil.auditDietaryTag(r, WellnessNutritionAndGroceryUtil.TAG_SATTVIC).passed
                            && !isLikelyNonVeg(r)) {
                        out.add(r);
                    }
                    break;
                case EKADASHI:
                case NAVRATRI_VRAT:
                    if (!isLikelyNonVeg(r) && !blob.contains("onion") && !blob.contains("garlic")
                            && !blob.contains("wheat") && !blob.contains("rice") && !blob.contains("turmeric")) {
                        out.add(r);
                    }
                    break;
                case RAMADAN_SUHOOR:
                    int prot = parseIntMetric(r.getProtein());
                    int fib = parseIntMetric(r.getFiber());
                    if (prot >= 10 || fib >= 4 || containsAny(blob, Arrays.asList("oats", "paratha", "egg", "curd", "lassi", "banana", "date"))) {
                        out.add(r);
                    }
                    break;
                case RAMADAN_IFTAR:
                    if (containsAny(blob, Arrays.asList("chaat", "soup", "salad", "shikanji", "lassi", "biryani", "curry", "kebab", "chole", "fruit", "date"))) {
                        out.add(r);
                    }
                    break;
                default:
                    break;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // #11 Cook Once, Eat Twice Carryover Planner
    // ------------------------------------------------------------------

    public static final class CarryoverSuggestion {
        public final String sourceDay;
        public final String nextDay;
        public final String recipeName;
        public final String transformationTip;

        public CarryoverSuggestion(
                @NonNull String sourceDay,
                @NonNull String nextDay,
                @NonNull String recipeName,
                @NonNull String transformationTip) {
            this.sourceDay = sourceDay;
            this.nextDay = nextDay;
            this.recipeName = recipeName;
            this.transformationTip = transformationTip;
        }
    }

    @NonNull
    public static List<CarryoverSuggestion> planCarryoverMeals(
            @Nullable List<MealPlanEntity> plans,
            @Nullable Map<Integer, RecipeEntity> byId) {
        List<CarryoverSuggestion> out = new ArrayList<>();
        if (plans == null || byId == null) return out;
        for (MealPlanEntity mp : plans) {
            if (mp == null || !"Dinner".equalsIgnoreCase(safe(mp.getMealType()))) continue;
            RecipeEntity r = byId.get(mp.getRecipeId());
            if (r == null) continue;
            String nameLower = safeLower(r.getName());
            if (containsAny(nameLower, BATCH_FRIENDLY_CUES)) {
                int idx = DAYS.indexOf(mp.getDayOfWeek());
                String nextDay = (idx >= 0) ? DAYS.get((idx + 1) % DAYS.size()) : "Next Day";
                List<String> remixes = IndianKitchenCompanionUtil.findLeftoverRemixes(r.getName());
                String tip = remixes.isEmpty()
                        ? "Double the batch and pack half for tomorrow's lunch box."
                        : remixes.get(0);
                out.add(new CarryoverSuggestion(mp.getDayOfWeek(), nextDay, safe(r.getName()), tip));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // #12 Evening Overnight Prep Nudge Builder
    // ------------------------------------------------------------------

    @NonNull
    public static List<String> buildOvernightPrepChecklist(
            @Nullable List<MealPlanEntity> tomorrowPlans,
            @Nullable Map<Integer, RecipeEntity> byId) {
        List<String> items = new ArrayList<>();
        if (tomorrowPlans == null || byId == null) return items;
        Set<Integer> seen = new HashSet<>();
        for (MealPlanEntity mp : tomorrowPlans) {
            if (mp == null || !seen.add(mp.getRecipeId())) continue;
            RecipeEntity r = byId.get(mp.getRecipeId());
            if (r == null) continue;
            String text = safe(r.getIngredients()) + " " + safe(r.getInstructions());
            int hours = IndianKitchenCompanionUtil.detectSoakOrFermentHours(text);
            if (hours > 0) {
                items.add(String.format(Locale.ROOT,
                        "%s (%s): start prep tonight (%d hr lead time).",
                        safe(r.getName()), safe(mp.getMealType()), hours));
            } else if (safeLower(text).contains("frozen") || safeLower(text).contains("thaw")) {
                items.add(String.format(Locale.ROOT,
                        "%s (%s): move frozen items to fridge to thaw overnight.",
                        safe(r.getName()), safe(mp.getMealType())));
            }
        }
        return items;
    }

    // ------------------------------------------------------------------
    // #13 Pantry Health and Turnover Score
    // ------------------------------------------------------------------

    public static final class PantryHealthReport {
        public final int scoreOutOf100;
        public final int usedCount;
        public final int wastedCount;
        public final List<String> topWastedItems;
        public final String advice;

        public PantryHealthReport(
                int scoreOutOf100,
                int usedCount,
                int wastedCount,
                @NonNull List<String> topWastedItems,
                @NonNull String advice) {
            this.scoreOutOf100 = scoreOutOf100;
            this.usedCount = usedCount;
            this.wastedCount = wastedCount;
            this.topWastedItems = topWastedItems;
            this.advice = advice;
        }
    }

    public static void recordPantryOutcome(
            @NonNull Context context, @NonNull String itemName, boolean wasted) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_PANTRY_HEALTH, Context.MODE_PRIVATE);
        SharedPreferences.Editor ed = prefs.edit();
        if (wasted) {
            ed.putInt(KEY_WASTED_COUNT, prefs.getInt(KEY_WASTED_COUNT, 0) + 1);
            String key = KEY_WASTED_PREFIX + safeLower(itemName);
            ed.putInt(key, prefs.getInt(key, 0) + 1);
        } else {
            ed.putInt(KEY_USED_COUNT, prefs.getInt(KEY_USED_COUNT, 0) + 1);
        }
        ed.apply();
    }

    @NonNull
    public static PantryHealthReport computePantryHealthScore(
            @NonNull Context context, @Nullable List<PantryItemEntity> pantry, long nowMillis) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_PANTRY_HEALTH, Context.MODE_PRIVATE);
        int used = prefs.getInt(KEY_USED_COUNT, 0);
        int wasted = prefs.getInt(KEY_WASTED_COUNT, 0);

        int currentlyExpired = 0;
        if (pantry != null) {
            for (PantryItemEntity item : pantry) {
                if (item != null && item.isAvailable() && item.getExpiryDateMillis() != null
                        && item.getExpiryDateMillis() < nowMillis) {
                    currentlyExpired++;
                }
            }
        }
        int totalEvents = used + wasted + currentlyExpired;
        int score = totalEvents == 0 ? 100
                : Math.max(0, Math.min(100, (int) Math.round((used * 100.0) / totalEvents)));

        List<Map.Entry<String, Integer>> wasteEntries = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(KEY_WASTED_PREFIX) && e.getValue() instanceof Integer) {
                wasteEntries.add(new HashMap.SimpleEntry<>(
                        e.getKey().substring(KEY_WASTED_PREFIX.length()), (Integer) e.getValue()));
            }
        }
        Collections.sort(wasteEntries, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
        List<String> topWasted = new ArrayList<>();
        for (int i = 0; i < Math.min(3, wasteEntries.size()); i++) {
            topWasted.add(wasteEntries.get(i).getKey() + " (" + wasteEntries.get(i).getValue() + "x)");
        }

        String advice = score >= 80
                ? "Great pantry turnover. Keep buying fresh staples in right sized packs."
                : "Try smaller packs for top wasted items and cook Use First recipes midweek.";
        return new PantryHealthReport(score, used, wasted + currentlyExpired, topWasted, advice);
    }

    // ------------------------------------------------------------------
    // #14 Grocery Package Size Optimizer
    // ------------------------------------------------------------------

    public static final class PackSizeRecommendation {
        public final String recommendedPack;
        public final boolean spoilageRisk;
        public final String explanation;

        public PackSizeRecommendation(
                @NonNull String recommendedPack,
                boolean spoilageRisk,
                @NonNull String explanation) {
            this.recommendedPack = recommendedPack;
            this.spoilageRisk = spoilageRisk;
            this.explanation = explanation;
        }
    }

    @NonNull
    public static PackSizeRecommendation optimizeGroceryPackSize(
            @NonNull String itemName,
            double monthlyUsageGrams,
            double smallGrams,
            double smallPrice,
            double bulkGrams,
            double bulkPrice,
            int shelfLifeDays) {
        WellnessNutritionAndGroceryUtil.BulkComparison priceCmp =
                WellnessNutritionAndGroceryUtil.compareBulkPrices(
                        "Small pack", smallGrams, smallPrice, "Bulk pack", bulkGrams, bulkPrice);
        double safeUsage = Math.max(1.0, monthlyUsageGrams);
        double monthsToFinishBulk = bulkGrams / safeUsage;
        double daysToFinishBulk = monthsToFinishBulk * 30.0;
        boolean spoilageRisk = shelfLifeDays > 0 && daysToFinishBulk > shelfLifeDays;

        if (spoilageRisk) {
            return new PackSizeRecommendation(
                    "Small pack",
                    true,
                    String.format(Locale.ROOT,
                            "%s bulk pack lasts ~%.0f days vs %d day shelf life. Buy smaller to prevent waste.",
                            itemName, daysToFinishBulk, shelfLifeDays));
        }
        return new PackSizeRecommendation(
                priceCmp.winnerLabel,
                false,
                String.format(Locale.ROOT,
                        "%s wins (saves %.1f%% per 100g) and finishes within ~%.0f days.",
                        priceCmp.winnerLabel, priceCmp.percentSaved, daysToFinishBulk));
    }

    // ------------------------------------------------------------------
    // #15 Pantry Aware Substitute Compatibility Ranker
    // ------------------------------------------------------------------

    public static final class RankedSubstitute {
        public final String option;
        public final String culinaryRole;
        public final boolean inPantry;

        public RankedSubstitute(@NonNull String option, @NonNull String culinaryRole, boolean inPantry) {
            this.option = option;
            this.culinaryRole = culinaryRole;
            this.inPantry = inPantry;
        }
    }

    @NonNull
    public static List<RankedSubstitute> rankPantryAwareSubstitutes(
            @Nullable String ingredient, @Nullable List<PantryItemEntity> pantry) {
        List<String> base = IndianKitchenCompanionUtil.findSubstitutes(safe(ingredient));
        String role = detectCulinaryRole(safeLower(ingredient));
        Set<String> availableNames = new HashSet<>();
        if (pantry != null) {
            for (PantryItemEntity p : pantry) {
                if (p != null && p.isAvailable()) {
                    availableNames.add(safeLower(p.getName()));
                }
            }
        }
        List<RankedSubstitute> ranked = new ArrayList<>();
        for (String opt : base) {
            String optLower = safeLower(opt);
            boolean hit = false;
            for (String avail : availableNames) {
                if (!avail.isEmpty() && (optLower.contains(avail) || avail.contains(optLower))) {
                    hit = true;
                    break;
                }
            }
            ranked.add(new RankedSubstitute(opt, role, hit));
        }
        Collections.sort(ranked, (a, b) -> Boolean.compare(b.inPantry, a.inPantry));
        return ranked;
    }

    private static String detectCulinaryRole(String lower) {
        if (containsAny(lower, Arrays.asList("lemon", "lime", "vinegar", "tamarind", "imli", "amchur", "curd", "yogurt"))) {
            return "Acid / Tang";
        }
        if (containsAny(lower, Arrays.asList("ghee", "butter", "oil", "cream"))) {
            return "Fat / Richness";
        }
        if (containsAny(lower, Arrays.asList("cornstarch", "besan", "maida", "flour", "cashew"))) {
            return "Thickener / Binder";
        }
        if (containsAny(lower, Arrays.asList("sugar", "jaggery", "gur", "honey", "date"))) {
            return "Sweetener";
        }
        return "Aromatic / Flavor";
    }

    // ------------------------------------------------------------------
    // #16 Reorder Lead Time Predictor (Aligned to Shopping Day)
    // ------------------------------------------------------------------

    public static final class ReorderAdvice {
        public final String itemName;
        public final int estimatedCycleDays;
        public final int daysUntilStockout;
        public final boolean buyOnNextTrip;
        public final String message;

        public ReorderAdvice(
                @NonNull String itemName,
                int estimatedCycleDays,
                int daysUntilStockout,
                boolean buyOnNextTrip,
                @NonNull String message) {
            this.itemName = itemName;
            this.estimatedCycleDays = estimatedCycleDays;
            this.daysUntilStockout = daysUntilStockout;
            this.buyOnNextTrip = buyOnNextTrip;
            this.message = message;
        }
    }

    @NonNull
    public static ReorderAdvice predictReorderForShoppingDay(
            @NonNull Context context,
            @NonNull String itemName,
            int preferredShoppingCalendarDay,
            long lastPurchasedMillis,
            long nowMillis) {
        int cycle = ZeroWasteAndSeasonalUtil.estimateRestockIntervalDays(context, itemName);
        if (cycle <= 0) cycle = 7;

        long dayMs = 24L * 60L * 60L * 1000L;
        int daysSinceLast = lastPurchasedMillis > 0 ? Math.max(0, (int) ((nowMillis - lastPurchasedMillis) / dayMs)) : cycle;
        int daysLeft = Math.max(0, cycle - daysSinceLast);

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMillis);
        int today = cal.get(Calendar.DAY_OF_WEEK);
        int daysToShop = (preferredShoppingCalendarDay - today + 7) % 7;
        int daysToFollowingShop = daysToShop + 7;

        boolean buyNow = daysLeft <= daysToFollowingShop;
        String msg = buyNow
                ? String.format(Locale.ROOT, "Add %s now: runs out in ~%d days (before the trip after next).", itemName, daysLeft)
                : String.format(Locale.ROOT, "%s has ~%d days left; wait until your following shopping trip.", itemName, daysLeft);
        return new ReorderAdvice(itemName, cycle, daysLeft, buyNow, msg);
    }

    private static boolean isLikelyNonVeg(RecipeEntity r) {
        String blob = safeLower(r.getName()) + " " + safeLower(r.getIngredients()) + " " + safeLower(r.getDietaryTags());
        if (blob.contains("eggless")) {
            blob = blob.replace("eggless", "");
        }
        return containsAny(blob, NON_VEG_CUES);
    }

    private static int parseIntMetric(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0;
        StringBuilder digits = new StringBuilder();
        boolean seenDigit = false;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (Character.isDigit(ch)) {
                digits.append(ch);
                seenDigit = true;
            } else if (seenDigit && ch == '.') {
                break;
            } else if (seenDigit) {
                break;
            }
        }
        if (digits.length() == 0) return 0;
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static double valueOrDefault(Map<Integer, Double> map, int key) {
        Double v = map.get(key);
        return v == null ? 0.0 : v;
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    @NonNull
    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }

    @NonNull
    private static String safeLower(@Nullable String s) {
        return safe(s).trim().toLowerCase(Locale.ROOT);
    }
}
