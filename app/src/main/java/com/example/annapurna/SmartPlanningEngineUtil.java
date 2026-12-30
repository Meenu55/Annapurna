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
 * Offline personalized meal planning engine covering decision fatigue dinner
 * picking, ingredient repetition guards, shared batch prep discovery,
 * perishable finish chains, weather/time aware ranking nudges, and learned
 * household eating rhythms.
 */
public final class SmartPlanningEngineUtil {

    private static final String PREFS_RHYTHM = "annapurna_smart_rhythm";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final List<String> STAR_INGREDIENTS = Arrays.asList(
            "paneer", "potato", "aloo", "chickpea", "chole", "rajma",
            "chicken", "egg", "fish", "mutton", "palak", "spinach", "dal"
    );

    private static final List<String> BATCH_PREP_ITEMS = Arrays.asList(
            "onion", "garlic", "ginger", "tomato", "spinach", "potato",
            "coriander", "carrot", "cauliflower", "green chili", "peas"
    );

    private SmartPlanningEngineUtil() {
    }

    /** Single ranked recommendation for "Cook tonight". */
    public static final class DinnerPick {
        public final RecipeEntity recipe;
        public final int score;
        public final String reason;

        public DinnerPick(RecipeEntity recipe, int score, String reason) {
            this.recipe = recipe;
            this.score = score;
            this.reason = reason;
        }
    }

    /** Returns up to 3 realistic dinner choices to eliminate decision fatigue. */
    public static List<DinnerPick> pickCookTonight(
            @Nullable List<RecipeEntity> vault,
            @Nullable List<PantryItemEntity> pantry,
            long nowMillis,
            int maxResults) {
        if (vault == null || vault.isEmpty() || maxResults <= 0) {
            return Collections.emptyList();
        }
        Set<String> availablePantry = new HashSet<>();
        if (pantry != null) {
            for (PantryItemEntity p : pantry) {
                if (p != null && p.isAvailable() && p.getName() != null) {
                    availablePantry.add(
                            SmartPantryAndNutritionBrainUtil.canonicalIngredientId(p.getName()));
                }
            }
        }

        List<DinnerPick> scored = new ArrayList<>();
        for (RecipeEntity recipe : vault) {
            if (recipe == null || "Beverages".equalsIgnoreCase(recipe.getCategory())) continue;
            int score = 0;
            List<String> reasons = new ArrayList<>();
            int totalTime = recipe.getPrepTimeMinutes() + recipe.getCookTimeMinutes();
            if (totalTime > 0 && totalTime <= 30) {
                score += 25;
                reasons.add("Quick (" + totalTime + "m)");
            }
            if (recipe.getLastCookedAtMillis() == 0L || (nowMillis - recipe.getLastCookedAtMillis()) >= 21L * DAY_MS) {
                score += 20;
                reasons.add("Not made recently");
            }
            int pantryHits = countCanonicalPantryHits(recipe.getIngredients(), availablePantry);
            if (pantryHits > 0) {
                score += Math.min(35, pantryHits * 8);
                reasons.add(pantryHits + " pantry matches");
            }
            if (recipe.isFavorite()) {
                score += 10;
            }
            String reason = reasons.isEmpty() ? "Good everyday match" : joinComma(reasons);
            scored.add(new DinnerPick(recipe, score, reason));
        }

        Collections.sort(scored, (a, b) -> Integer.compare(b.score, a.score));
        return scored.subList(0, Math.min(maxResults, scored.size()));
    }

    private static int countCanonicalPantryHits(@Nullable String ingredients, Set<String> available) {
        if (ingredients == null || available.isEmpty()) return 0;
        int hits = 0;
        for (String line : ingredients.split("\\r?\\n")) {
            if (line.trim().isEmpty()) continue;
            String id = SmartPantryAndNutritionBrainUtil.canonicalIngredientId(line);
            if (available.contains(id)) hits++;
        }
        return hits;
    }

    /** Back to back ingredient repetition alert across meal plan days. */
    public static final class FatigueWarning {
        public final String ingredient;
        public final String firstDay;
        public final String secondDay;
        public final String message;

        public FatigueWarning(String ingredient, String firstDay, String secondDay, String message) {
            this.ingredient = ingredient;
            this.firstDay = firstDay;
            this.secondDay = secondDay;
            this.message = message;
        }
    }

    public static List<FatigueWarning> detectPlanFatigue(
            @Nullable List<MealPlanEntity> plans,
            @Nullable Map<Integer, RecipeEntity> recipeMap) {
        if (plans == null || plans.size() < 2 || recipeMap == null) {
            return Collections.emptyList();
        }
        List<String> weekOrder = Arrays.asList(
                "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday");
        Map<String, Set<String>> dayIngredients = new HashMap<>();
        for (MealPlanEntity plan : plans) {
            if (plan == null || plan.getDayOfWeek() == null) continue;
            RecipeEntity r = recipeMap.get(plan.getRecipeId());
            if (r == null) continue;
            String text = (safe(r.getName()) + " " + safe(r.getIngredients())).toLowerCase(Locale.ROOT);
            Set<String> stars = dayIngredients.get(plan.getDayOfWeek());
            if (stars == null) {
                stars = new HashSet<>();
                dayIngredients.put(plan.getDayOfWeek(), stars);
            }
            for (String star : STAR_INGREDIENTS) {
                if (text.contains(star)) stars.add(star);
            }
        }

        List<FatigueWarning> warnings = new ArrayList<>();
        for (int i = 0; i < weekOrder.size() - 1; i++) {
            String d1 = weekOrder.get(i);
            String d2 = weekOrder.get(i + 1);
            Set<String> s1 = dayIngredients.get(d1);
            Set<String> s2 = dayIngredients.get(d2);
            if (s1 == null || s2 == null) continue;
            for (String star : s1) {
                if (s2.contains(star)) {
                    warnings.add(new FatigueWarning(
                            star, d1, d2,
                            "Back to back " + star + " on " + d1 + " and " + d2 + ". Consider swapping one day for variety."));
                    break;
                }
            }
        }
        return warnings;
    }

    /** Shared prep work across multiple upcoming recipes. */
    public static final class SharedPrepItem {
        public final String ingredient;
        public final int recipeCount;
        public final List<String> recipeNames;

        public SharedPrepItem(String ingredient, int recipeCount, List<String> recipeNames) {
            this.ingredient = ingredient;
            this.recipeCount = recipeCount;
            this.recipeNames = recipeNames;
        }
    }

    public static List<SharedPrepItem> findSharedBatchPrep(
            @Nullable List<MealPlanEntity> upcomingPlans,
            @Nullable Map<Integer, RecipeEntity> recipeMap) {
        if (upcomingPlans == null || upcomingPlans.isEmpty() || recipeMap == null) {
            return Collections.emptyList();
        }
        Map<String, List<String>> map = new HashMap<>();
        Set<Integer> seenIds = new HashSet<>();
        for (MealPlanEntity p : upcomingPlans) {
            if (p == null || !seenIds.add(p.getRecipeId())) continue;
            RecipeEntity r = recipeMap.get(p.getRecipeId());
            if (r == null) continue;
            String low = safe(r.getIngredients()).toLowerCase(Locale.ROOT);
            for (String item : BATCH_PREP_ITEMS) {
                if (low.contains(item)) {
                    List<String> list = map.get(item);
                    if (list == null) {
                        list = new ArrayList<>();
                        map.put(item, list);
                    }
                    list.add(safe(r.getName()));
                }
            }
        }
        List<SharedPrepItem> shared = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : map.entrySet()) {
            if (e.getValue().size() >= 2) {
                shared.add(new SharedPrepItem(e.getKey(), e.getValue().size(), e.getValue()));
            }
        }
        Collections.sort(shared, (a, b) -> Integer.compare(b.recipeCount, a.recipeCount));
        return shared;
    }

    /** Finds a 2 dish vault sequence that uses up a single perishable ingredient. */
    public static List<RecipeEntity> buildPerishableFinishChain(
            @Nullable String perishableKeyword, @Nullable List<RecipeEntity> vault) {
        if (perishableKeyword == null || perishableKeyword.trim().isEmpty() || vault == null) {
            return Collections.emptyList();
        }
        String canonical = SmartPantryAndNutritionBrainUtil.canonicalIngredientId(perishableKeyword);
        List<RecipeEntity> matches = new ArrayList<>();
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            String hay = safe(r.getName()) + "\n" + safe(r.getIngredients());
            if (SmartPantryAndNutritionBrainUtil.containsCanonicalIngredient(hay, canonical)) {
                matches.add(r);
            }
        }
        Collections.sort(matches, Comparator.comparingInt(
                r -> r.getPrepTimeMinutes() + r.getCookTimeMinutes()));
        return matches.size() > 2 ? matches.subList(0, 2) : matches;
    }

    /** Ranks recipes higher for HOT, RAINY, CHILLY, or LATE_WEEKNIGHT context. */
    public static List<RecipeEntity> rankByContextMood(
            @Nullable List<RecipeEntity> vault, @Nullable String contextMood) {
        if (vault == null || vault.isEmpty()) return Collections.emptyList();
        String mood = safe(contextMood).toUpperCase(Locale.ROOT);
        List<RecipeEntity> copy = new ArrayList<>(vault);
        Collections.sort(copy, (a, b) -> Integer.compare(scoreMood(b, mood), scoreMood(a, mood)));
        return copy;
    }

    private static int scoreMood(RecipeEntity r, String mood) {
        String text = (safe(r.getName()) + " " + safe(r.getCategory()) + " " + safe(r.getOccasion()))
                .toLowerCase(Locale.ROOT);
        int totalTime = r.getPrepTimeMinutes() + r.getCookTimeMinutes();
        if ("HOT".equals(mood)) {
            if (text.contains("curd") || text.contains("raita") || text.contains("chaas")
                    || text.contains("lassi") || text.contains("shikanji") || text.contains("lemon")) return 10;
        } else if ("RAINY".equals(mood) || "CHILLY".equals(mood)) {
            if (text.contains("chai") || text.contains("khichdi") || text.contains("pakora")
                    || text.contains("kadhi") || text.contains("soup") || text.contains("haldi")) return 10;
        } else if ("LATE_WEEKNIGHT".equals(mood)) {
            if (totalTime > 0 && totalTime <= 25) return 10;
        }
        return 0;
    }

    /** Records household meal slot habits (e.g. WEEKDAY_BREAKFAST, SUNDAY_LUNCH). */
    public static void recordSlotChoice(
            @NonNull Context context, @NonNull String slotBucket, int recipeId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE);
        String key = slotBucket.toUpperCase(Locale.ROOT) + "_" + recipeId;
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply();
    }

    public static List<RecipeEntity> rankForHouseholdRhythm(
            @NonNull Context context, @NonNull String slotBucket, @Nullable List<RecipeEntity> vault) {
        if (vault == null || vault.isEmpty()) return Collections.emptyList();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_RHYTHM, Context.MODE_PRIVATE);
        String prefix = slotBucket.toUpperCase(Locale.ROOT) + "_";
        List<RecipeEntity> copy = new ArrayList<>(vault);
        Collections.sort(copy, (a, b) -> Integer.compare(
                prefs.getInt(prefix + b.getId(), 0),
                prefs.getInt(prefix + a.getId(), 0)));
        return copy;
    }

    private static String joinComma(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }
}
