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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Offline companion engine providing accompaniment pairings (checking the user's
 * saved vault first), glycemic friendly grain and flour swaps, daily meal slot
 * calorie pacing, and homemade versus restaurant savings comparisons.
 */
public final class SmartPairingAndSwapUtil {

    private static final String PREFS_RESTAURANT = "annapurna_restaurant_compare";

    private SmartPairingAndSwapUtil() {
    }

    /** Single suggested side, chutney, raita, bread, or drink pairing. */
    public static final class PairingSuggestion {
        public final String label;
        public final String category;
        public final String reason;
        public final int matchedRecipeId;
        public final String matchedRecipeName;

        public PairingSuggestion(
                @NonNull String label,
                @NonNull String category,
                @NonNull String reason,
                int matchedRecipeId,
                @NonNull String matchedRecipeName) {
            this.label = label;
            this.category = category;
            this.reason = reason;
            this.matchedRecipeId = matchedRecipeId;
            this.matchedRecipeName = matchedRecipeName;
        }

        public boolean isInVault() {
            return matchedRecipeId > 0 && !matchedRecipeName.isEmpty();
        }
    }

    private static final class PairingRule {
        final String[] dishTriggers;
        final String label;
        final String category;
        final String reason;
        final String[] vaultTokens;

        PairingRule(String[] dishTriggers, String label, String category,
                    String reason, String[] vaultTokens) {
            this.dishTriggers = dishTriggers;
            this.label = label;
            this.category = category;
            this.reason = reason;
            this.vaultTokens = vaultTokens;
        }
    }

    private static final List<PairingRule> PAIRING_RULES = Arrays.asList(
            new PairingRule(
                    new String[]{"paratha", "thepla", "puri", "bhature", "chole", "samosa", "pakora", "tikki"},
                    "Mint Coriander Chutney", "Chutney",
                    "Bright herb acidity balances rich stuffed breads and spiced fillings.",
                    new String[]{"mint coriander", "hari chutney", "green chutney", "mint chutney"}),
            new PairingRule(
                    new String[]{"paratha", "biryani", "pulao", "khichdi", "jeera rice", "tehri", "chole", "rajma"},
                    "Cucumber Raita", "Raita",
                    "Cool yogurt and crisp cucumber soften warm spices cleanly.",
                    new String[]{"cucumber raita", "kheera raita", "raita"}),
            new PairingRule(
                    new String[]{"biryani", "pulao", "khichdi", "dal", "paratha", "pav bhaji"},
                    "Boondi Raita", "Raita",
                    "Roasted gram pearls add pleasant crunch alongside spiced rice dishes.",
                    new String[]{"boondi raita", "boondi"}),
            new PairingRule(
                    new String[]{"idli", "dosa", "uttapam", "vada", "upma", "pongal", "appe"},
                    "Coconut Chutney", "Chutney",
                    "Mild coconut creaminess rounds out tangy fermented batter dishes.",
                    new String[]{"coconut chutney", "nariyal chutney"}),
            new PairingRule(
                    new String[]{"dal", "khichdi", "kadhi", "rajma", "chole", "curry", "biryani", "sambar"},
                    "Roasted Papad Masala", "Papad",
                    "Light crispy crunch contrasts soft curries and comforting lentils.",
                    new String[]{"papad", "masala papad"}),
            new PairingRule(
                    new String[]{"dal", "rajma", "chole", "curry", "paneer", "fish", "chicken", "mutton", "prawn", "egg curry", "kadhi"},
                    "Steamed Basmati Rice", "Rice",
                    "Fluffy aromatic rice soaks up rich home style gravies.",
                    new String[]{"steamed basmati", "jeera rice", "steamed rice", "rice"}),
            new PairingRule(
                    new String[]{"dal", "paneer", "sabzi", "bhindi", "gobhi", "bharta", "aloo", "chicken", "mutton", "egg curry", "keema", "lauki"},
                    "Whole Wheat Phulka", "Bread",
                    "Soft dry roasted rotis scoop up gravies and dry sabzis effortlessly.",
                    new String[]{"phulka", "roti", "chapati", "tawa paratha"}),
            new PairingRule(
                    new String[]{"paratha", "biryani", "chole", "rajma", "dal", "curry", "fish fry", "khichdi"},
                    "Masala Chaas", "Drink",
                    "Spiced buttermilk refreshes the palate and aids post meal digestion.",
                    new String[]{"masala chaas", "chaas", "buttermilk"}),
            new PairingRule(
                    new String[]{"paratha", "chole", "rajma", "samosa", "ladoo", "pakora", "omelette", "upma", "dosa"},
                    "Kadak Masala Chai", "Drink",
                    "Ginger and cardamom tea is the classic morning and evening pairing.",
                    new String[]{"masala chai", "adrak", "chai"}),
            new PairingRule(
                    new String[]{"chole", "paratha", "biryani", "dal makhani", "paneer", "tikka"},
                    "Sweet Punjabi Lassi", "Drink",
                    "Thick chilled yogurt calms bold garam masala and chili heat.",
                    new String[]{"lassi"}),
            new PairingRule(
                    new String[]{"idli", "dosa", "upma", "vada", "pongal"},
                    "South Indian Filter Coffee", "Drink",
                    "Strong decoction coffee completes a classic South Indian breakfast.",
                    new String[]{"filter coffee", "coffee"}),
            new PairingRule(
                    new String[]{"fish fry", "chicken", "pepper chicken", "egg bhurji", "pulao", "pakora", "paneer bhurji"},
                    "Shikanji (Nimbu Paani)", "Drink",
                    "Chilled lime and black salt cut through crispy and savory snacks.",
                    new String[]{"shikanji", "nimbu"}),
            new PairingRule(
                    new String[]{"dal", "khichdi", "sabzi", "paratha", "curd rice"},
                    "Homemade Mango Pickle", "Pickle",
                    "A tiny spoonful of tangy achar lifts simple everyday comfort food.",
                    new String[]{"pickle", "achar"})
    );

    /** Suggests accompaniments for the open recipe, matching saved vault recipes first. */
    public static List<PairingSuggestion> suggestPairings(
            @Nullable RecipeEntity currentRecipe,
            @Nullable List<RecipeEntity> vault) {
        if (currentRecipe == null) {
            return Collections.emptyList();
        }
        String haystack = (safeLower(currentRecipe.getName()) + " "
                + safeLower(currentRecipe.getCategory()) + " "
                + safeLower(currentRecipe.getIngredients())).trim();

        List<PairingSuggestion> inVault = new ArrayList<>();
        List<PairingSuggestion> classicIdeas = new ArrayList<>();
        Set<String> seenLabels = new HashSet<>();

        for (PairingRule rule : PAIRING_RULES) {
            if (!matchesAny(haystack, rule.dishTriggers)) {
                continue;
            }
            if (!seenLabels.add(rule.label.toLowerCase(Locale.ROOT))) {
                continue;
            }
            RecipeEntity vaultMatch = findBestVaultMatch(currentRecipe, vault, rule.vaultTokens);
            if (vaultMatch != null) {
                inVault.add(new PairingSuggestion(
                        rule.label, rule.category, rule.reason,
                        vaultMatch.getId(), safeText(vaultMatch.getName())));
            } else {
                classicIdeas.add(new PairingSuggestion(
                        rule.label, rule.category, rule.reason, 0, ""));
            }
        }

        if (inVault.isEmpty() && classicIdeas.isEmpty()) {
            // Sensible universal Indian home accompaniments for custom dishes.
            PairingRule[] fallback = new PairingRule[]{
                    PAIRING_RULES.get(0), PAIRING_RULES.get(1), PAIRING_RULES.get(7)
            };
            for (PairingRule rule : fallback) {
                RecipeEntity match = findBestVaultMatch(currentRecipe, vault, rule.vaultTokens);
                if (match != null) {
                    inVault.add(new PairingSuggestion(
                            rule.label, rule.category, rule.reason,
                            match.getId(), safeText(match.getName())));
                } else {
                    classicIdeas.add(new PairingSuggestion(
                            rule.label, rule.category, rule.reason, 0, ""));
                }
            }
        }

        List<PairingSuggestion> result = new ArrayList<>(inVault);
        result.addAll(classicIdeas);
        return result;
    }

    @Nullable
    private static RecipeEntity findBestVaultMatch(
            RecipeEntity current, @Nullable List<RecipeEntity> vault, String[] tokens) {
        if (vault == null || vault.isEmpty()) {
            return null;
        }
        String currentName = safeLower(current.getName());
        for (RecipeEntity candidate : vault) {
            if (candidate == null) continue;
            if (current.getId() > 0 && candidate.getId() == current.getId()) continue;
            String name = safeLower(candidate.getName());
            if (name.isEmpty() || name.equals(currentName)) continue;
            if (matchesAny(name, tokens)) {
                return candidate;
            }
        }
        return null;
    }

    /** Offline swap guidance for lower glycemic grains, flours, and sweeteners. */
    public static final class GrainSwap {
        public final String baseItem;
        public final String[] matchTokens;
        public final String swapOption;
        public final String ratioNote;
        public final String hydrationAdjustment;
        public final String textureNote;

        public GrainSwap(String baseItem, String[] matchTokens, String swapOption,
                         String ratioNote, String hydrationAdjustment, String textureNote) {
            this.baseItem = baseItem;
            this.matchTokens = matchTokens;
            this.swapOption = swapOption;
            this.ratioNote = ratioNote;
            this.hydrationAdjustment = hydrationAdjustment;
            this.textureNote = textureNote;
        }
    }

    private static final List<GrainSwap> GRAIN_SWAPS = Collections.unmodifiableList(Arrays.asList(
            new GrainSwap("Maida (Refined Flour)",
                    new String[]{"maida", "all purpose flour", "all-purpose flour", "refined flour"},
                    "Whole Wheat Atta + 25% Ragi or Jowar",
                    "1:1 by weight",
                    "Add 1 to 2 tbsp extra warm water per cup and rest dough 15 min.",
                    "Lower GI with nutty aroma and slightly firmer crumb; great for flatbreads and pancakes."),
            new GrainSwap("White Rice",
                    new String[]{"white rice", "basmati", "sona masoori", "cooked rice"},
                    "Foxtail Millet (Kangni) or Barnyard Millet",
                    "1 cup millet per 1 cup rice",
                    "Use 2 cups water per 1 cup soaked millet (soak 20 min first).",
                    "Fluffy grain separation for pulao, lemon rice, and curd rice with steady energy release."),
            new GrainSwap("White Rice (Khichdi / Dosa)",
                    new String[]{"rice", "idli rice", "dosa rice"},
                    "Steel Cut Oats or Hand Pounded Brown Rice",
                    "Replace 50% to 100% of rice",
                    "Increase water by 20% and simmer 8 to 10 min longer.",
                    "Higher soluble fiber and creamy bite; blends smoothly in khichdi and idli batter."),
            new GrainSwap("Whole Wheat Atta (Flatbreads)",
                    new String[]{"wheat flour", "atta", "whole wheat"},
                    "Jowar (Sorghum) or Bajra (Pearl Millet) Flour",
                    "Start 50:50 with atta, move to 100% with practice",
                    "Knead with hot water to activate starch binding; roll gently.",
                    "Earthy flavor, rich in minerals and fiber, naturally gluten free when used pure."),
            new GrainSwap("Refined White Sugar",
                    new String[]{"sugar", "white sugar", "caster sugar", "icing sugar"},
                    "Date Paste, Unrefined Jaggery, or Stevia",
                    "Use 3/4 cup date paste or jaggery per 1 cup sugar",
                    "Reduce liquid by 2 tbsp per cup when using moist date paste.",
                    "Adds caramel depth and trace minerals while avoiding sharp sweetness spikes."),
            new GrainSwap("Sooji (Semolina)",
                    new String[]{"sooji", "rava", "semolina"},
                    "Rolled Oats (coarsely pulsed) or Broken Daliya",
                    "1:1 by cup",
                    "Dry roast 3 min first and add 1/4 cup extra water per cup.",
                    "Heartier chew and much higher fiber for morning upma, chilla, and idli."),
            new GrainSwap("White Bread / Breadcrumbs",
                    new String[]{"bread", "breadcrumb", "breadcrumbs"},
                    "Roasted Besan (Gram Flour) or Crushed Oats",
                    "3/4 cup besan or oats per 1 cup crumbs",
                    "No extra liquid needed for binding tikkis; add 1 tbsp curd if dry.",
                    "Crisp golden crust with extra plant protein and lower starch density.")
    ));

    public static List<GrainSwap> getAllGrainSwaps() {
        return GRAIN_SWAPS;
    }

    /** Returns grain swaps matching the provided ingredients text first, or empty if none match. */
    public static List<GrainSwap> findMatchingGrainSwaps(@Nullable String ingredientsText) {
        String lower = safeLower(ingredientsText);
        if (lower.isEmpty()) {
            return Collections.emptyList();
        }
        List<GrainSwap> matches = new ArrayList<>();
        for (GrainSwap swap : GRAIN_SWAPS) {
            if (matchesAny(lower, swap.matchTokens)) {
                matches.add(swap);
            }
        }
        return matches;
    }

    /** Daily meal slot calorie and protein pacing breakdown. */
    public static final class MealSlotPacing {
        public final int breakfastCal;
        public final int lunchCal;
        public final int snacksCal;
        public final int dinnerCal;
        public final int totalCal;

        public final int breakfastPct;
        public final int lunchPct;
        public final int snacksPct;
        public final int dinnerPct;

        public final int breakfastProt;
        public final int lunchProt;
        public final int snacksProt;
        public final int dinnerProt;
        public final int totalProt;

        public final String adviceCode; // "empty", "light_morning", "heavy_dinner", "low_protein_morning", "balanced"

        public MealSlotPacing(int breakfastCal, int lunchCal, int snacksCal, int dinnerCal,
                              int breakfastPct, int lunchPct, int snacksPct, int dinnerPct,
                              int breakfastProt, int lunchProt, int snacksProt, int dinnerProt,
                              String adviceCode) {
            this.breakfastCal = Math.max(0, breakfastCal);
            this.lunchCal = Math.max(0, lunchCal);
            this.snacksCal = Math.max(0, snacksCal);
            this.dinnerCal = Math.max(0, dinnerCal);
            this.totalCal = this.breakfastCal + this.lunchCal + this.snacksCal + this.dinnerCal;
            this.breakfastPct = breakfastPct;
            this.lunchPct = lunchPct;
            this.snacksPct = snacksPct;
            this.dinnerPct = dinnerPct;
            this.breakfastProt = Math.max(0, breakfastProt);
            this.lunchProt = Math.max(0, lunchProt);
            this.snacksProt = Math.max(0, snacksProt);
            this.dinnerProt = Math.max(0, dinnerProt);
            this.totalProt = this.breakfastProt + this.lunchProt + this.snacksProt + this.dinnerProt;
            this.adviceCode = adviceCode;
        }
    }

    public static MealSlotPacing calculateMealSlotPacing(
            int breakfastCal, int lunchCal, int snacksCal, int dinnerCal,
            int breakfastProt, int lunchProt, int snacksProt, int dinnerProt) {
        int b = Math.max(0, breakfastCal);
        int l = Math.max(0, lunchCal);
        int s = Math.max(0, snacksCal);
        int d = Math.max(0, dinnerCal);
        int total = b + l + s + d;
        if (total <= 0) {
            return new MealSlotPacing(0, 0, 0, 0, 0, 0, 0, 0,
                    breakfastProt, lunchProt, snacksProt, dinnerProt, "empty");
        }
        int bPct = (int) Math.round(b * 100.0 / total);
        int lPct = (int) Math.round(l * 100.0 / total);
        int sPct = (int) Math.round(s * 100.0 / total);
        int dPct = Math.max(0, 100 - bPct - lPct - sPct);

        int bp = Math.max(0, breakfastProt);
        int lp = Math.max(0, lunchProt);
        int sp = Math.max(0, snacksProt);
        int dp = Math.max(0, dinnerProt);
        int totalProt = bp + lp + sp + dp;

        String advice = "balanced";
        if (total >= 600) {
            if (bPct < 15) {
                advice = "light_morning";
            } else if (dPct > 42) {
                advice = "heavy_dinner";
            } else if (totalProt >= 35 && bp < 10) {
                advice = "low_protein_morning";
            }
        }
        return new MealSlotPacing(b, l, s, d, bPct, lPct, sPct, dPct, bp, lp, sp, dp, advice);
    }

    /** Optional homemade versus restaurant comparison record persisted per recipe. */
    public static final class RestaurantComparison {
        public final int recipeId;
        public final int restaurantCalories;
        public final double restaurantPrice;
        public final double homemadePrice;
        public final int cookCount;

        public RestaurantComparison(int recipeId, int restaurantCalories,
                                    double restaurantPrice, double homemadePrice, int cookCount) {
            this.recipeId = recipeId;
            this.restaurantCalories = Math.max(0, restaurantCalories);
            this.restaurantPrice = Math.max(0.0, restaurantPrice);
            this.homemadePrice = Math.max(0.0, homemadePrice);
            this.cookCount = Math.max(1, cookCount);
        }
    }

    /** Calculated per serving and cumulative savings summary. */
    public static final class ComparisonSummary {
        public final int homemadeCalories;
        public final int restaurantCalories;
        public final int caloriesSavedPerServing;
        public final int caloriesSavedPercent;
        public final double moneySavedPerServing;
        public final int totalCaloriesSaved;
        public final double totalMoneySaved;
        public final boolean hasData;

        public ComparisonSummary(int homemadeCalories, int restaurantCalories,
                                 int caloriesSavedPerServing, int caloriesSavedPercent,
                                 double moneySavedPerServing, int totalCaloriesSaved,
                                 double totalMoneySaved, boolean hasData) {
            this.homemadeCalories = homemadeCalories;
            this.restaurantCalories = restaurantCalories;
            this.caloriesSavedPerServing = caloriesSavedPerServing;
            this.caloriesSavedPercent = caloriesSavedPercent;
            this.moneySavedPerServing = moneySavedPerServing;
            this.totalCaloriesSaved = totalCaloriesSaved;
            this.totalMoneySaved = totalMoneySaved;
            this.hasData = hasData;
        }
    }

    public static ComparisonSummary computeComparisonSummary(
            int homemadeCalories, @Nullable RestaurantComparison comp) {
        if (comp == null || (comp.restaurantCalories <= 0 && comp.restaurantPrice <= 0.0)) {
            return new ComparisonSummary(homemadeCalories, 0, 0, 0, 0.0, 0, 0.0, false);
        }
        int safeHomeCal = Math.max(0, homemadeCalories);
        int calDiff = comp.restaurantCalories > 0 ? comp.restaurantCalories - safeHomeCal : 0;
        int pct = comp.restaurantCalories > 0
                ? (int) Math.round(calDiff * 100.0 / comp.restaurantCalories)
                : 0;
        double moneyDiff = comp.restaurantPrice > 0.0
                ? comp.restaurantPrice - comp.homemadePrice
                : 0.0;
        int times = Math.max(1, comp.cookCount);
        return new ComparisonSummary(
                safeHomeCal,
                comp.restaurantCalories,
                calDiff,
                pct,
                moneyDiff,
                calDiff * times,
                moneyDiff * times,
                true
        );
    }

    public static void saveComparison(@NonNull Context context, @NonNull RestaurantComparison comp) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_RESTAURANT, Context.MODE_PRIVATE);
        String key = "recipe_" + comp.recipeId;
        String value = comp.restaurantCalories + "|"
                + String.format(Locale.ROOT, "%.2f", comp.restaurantPrice) + "|"
                + String.format(Locale.ROOT, "%.2f", comp.homemadePrice);
        prefs.edit().putString(key, value).apply();
    }

    @Nullable
    public static RestaurantComparison loadComparison(
            @NonNull Context context, int recipeId, int cookCount) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_RESTAURANT, Context.MODE_PRIVATE);
        String raw = prefs.getString("recipe_" + recipeId, null);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String[] parts = raw.split("\\|");
        if (parts.length < 3) {
            return null;
        }
        try {
            int restCal = Integer.parseInt(parts[0].trim());
            double restPrice = Double.parseDouble(parts[1].trim());
            double homePrice = Double.parseDouble(parts[2].trim());
            return new RestaurantComparison(recipeId, restCal, restPrice, homePrice, cookCount);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static void clearComparison(@NonNull Context context, int recipeId) {
        context.getSharedPreferences(PREFS_RESTAURANT, Context.MODE_PRIVATE)
                .edit()
                .remove("recipe_" + recipeId)
                .apply();
    }

    public static ComparisonSummary computeVaultSavings(
            @NonNull Context context, @Nullable List<RecipeEntity> vault) {
        if (vault == null || vault.isEmpty()) {
            return new ComparisonSummary(0, 0, 0, 0, 0.0, 0, 0.0, false);
        }
        int totalCalSaved = 0;
        double totalMoneySaved = 0.0;
        int matched = 0;
        for (RecipeEntity recipe : vault) {
            if (recipe == null) continue;
            int times = Math.max(1, recipe.getCookCount());
            RestaurantComparison comp = loadComparison(context, recipe.getId(), times);
            if (comp == null) continue;
            int homeCal = parseCalories(recipe.getCalories());
            ComparisonSummary s = computeComparisonSummary(homeCal, comp);
            if (s.hasData) {
                totalCalSaved += s.totalCaloriesSaved;
                totalMoneySaved += s.totalMoneySaved;
                matched++;
            }
        }
        return new ComparisonSummary(0, 0, 0, 0, 0.0, totalCalSaved, totalMoneySaved, matched > 0);
    }

    private static int parseCalories(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0;
        try {
            return (int) Math.round(Double.parseDouble(raw.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static boolean matchesAny(String haystack, String[] tokens) {
        if (haystack == null || tokens == null) return false;
        for (String token : tokens) {
            if (token != null && !token.isEmpty() && haystack.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String safeLower(@Nullable String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private static String safeText(@Nullable String value) {
        return value == null ? "" : value.trim();
    }
}
