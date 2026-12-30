// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Offline Indian fitness nutrition swaps, paneer yield calculator, travel and
 * street food guides, supplement checklist, workout hydration, bodyweight
 * moving average log, adaptive TDEE estimator, and lifter grocery staples
 * (features 27 to 36).
 */
public final class GymIndianAndTrackingEngine {

    private static final String PREFS_TRACKING = "annapurna_gym_tracking";
    private static final String KEY_WEIGHT_LOG = "weight_log_v1";
    private static final String KEY_SUPP_PREFIX = "supp_done_";

    private GymIndianAndTrackingEngine() {
    }

    // #27 Complete Vegetarian Protein Combo Builder
    public static final class VegProteinCombo {
        public final String title;
        public final String pairing;
        public final String aminoBenefit;

        public VegProteinCombo(@NonNull String title, @NonNull String pairing, @NonNull String aminoBenefit) {
            this.title = title;
            this.pairing = pairing;
            this.aminoBenefit = aminoBenefit;
        }
    }

    @NonNull
    public static List<VegProteinCombo> getVegProteinCombos() {
        return Collections.unmodifiableList(Arrays.asList(
                new VegProteinCombo(
                        "Dal + Rice (Khichdi)",
                        "Moong/Toor dal paired with steamed rice",
                        "Methionine from rice balances lysine from dal for a complete profile."),
                new VegProteinCombo(
                        "Rajma + Chawal",
                        "Kidney beans paired with basmati or brown rice",
                        "Complete amino acid coverage plus slow release fiber."),
                new VegProteinCombo(
                        "Chole + Whole Wheat Roti",
                        "Chickpeas with wheat chapati",
                        "Grain and legume synergy delivering steady post workout carbs and protein."),
                new VegProteinCombo(
                        "Pesarattu + Curd / Dahi",
                        "Green moong batter dosa with thick curd",
                        "Dairy raises leucine while moong provides high fiber plant protein."),
                new VegProteinCombo(
                        "Soya Chunks + Poha / Pulao",
                        "Hydrated soya chunks folded into flattened rice or rice pulao",
                        "Complete soy protein boosted by quick glycogen carbs."),
                new VegProteinCombo(
                        "Besan Chilla + Paneer Stuffing",
                        "Chickpea flour crepe filled with grated low fat paneer",
                        "Pairs fast chickpea protein with slow digesting dairy casein.")
        ));
    }

    @NonNull
    public static String suggestVegComboComplement(@Nullable RecipeEntity recipe) {
        if (recipe == null) return "Pair legumes with whole grains or dairy for complete amino acids.";
        String blob = safeLower(recipe.getName()) + " " + safeLower(recipe.getIngredients());
        if (containsAny(blob, Arrays.asList("rajma", "chole", "chana", "dal", "lentil", "moong", "masoor"))) {
            if (!containsAny(blob, Arrays.asList("rice", "roti", "chapati", "wheat", "millets", "curd", "paneer"))) {
                return "Legume base detected. Pair with steamed rice, wheat roti, or curd to complete methionine and boost leucine.";
            }
            return "Already pairs legume and grain/dairy well for a complete amino acid profile.";
        }
        if (containsAny(blob, Arrays.asList("poha", "upma", "rice", "paratha", "roti", "idli", "dosa"))) {
            if (!containsAny(blob, Arrays.asList("dal", "paneer", "curd", "egg", "chicken", "soya", "sprout"))) {
                return "Carb dominant dish. Add dal, hung curd, soya granules, or paneer to hit a complete protein meal.";
            }
        }
        return "Balanced base. Add a bowl of curd or roasted chana on the side if extra protein is needed.";
    }

    // #28 25 g Protein Equivalent Swap Table
    public static final class ProteinEquivalent {
        public final String item;
        public final String portionFor25g;
        public final int approxCalories;

        public ProteinEquivalent(@NonNull String item, @NonNull String portionFor25g, int approxCalories) {
            this.item = item;
            this.portionFor25g = portionFor25g;
            this.approxCalories = approxCalories;
        }
    }

    @NonNull
    public static List<ProteinEquivalent> get25gProteinSwaps() {
        return Collections.unmodifiableList(Arrays.asList(
                new ProteinEquivalent("Whey Protein Isolate", "1 scoop (~30 g)", 115),
                new ProteinEquivalent("Egg Whites", "7 large whites (~230 g)", 120),
                new ProteinEquivalent("Chicken Breast (raw)", "110 g", 130),
                new ProteinEquivalent("Rohu / Tilapia Fish (raw)", "130 g", 145),
                new ProteinEquivalent("Soya Chunks (dry weight)", "48 g", 165),
                new ProteinEquivalent("Low Fat Paneer", "125 g", 240),
                new ProteinEquivalent("Whole Boiled Eggs", "4 large eggs", 285),
                new ProteinEquivalent("Greek Yogurt / Hung Curd", "250 g", 180),
                new ProteinEquivalent("Tofu (extra firm)", "175 g", 215),
                new ProteinEquivalent("Moong / Toor Dal (dry)", "115 g", 395)
        ));
    }

    // #29 Homemade Low Fat Paneer Yield Calculator
    public static final class PaneerYieldResult {
        public final double milkLiters;
        public final int estimatedPaneerGrams;
        public final double estimatedProteinGrams;
        public final int estimatedCalories;
        public final int lemonJuiceTbsp;

        public PaneerYieldResult(
                double milkLiters,
                int estimatedPaneerGrams,
                double estimatedProteinGrams,
                int estimatedCalories,
                int lemonJuiceTbsp) {
            this.milkLiters = milkLiters;
            this.estimatedPaneerGrams = estimatedPaneerGrams;
            this.estimatedProteinGrams = estimatedProteinGrams;
            this.estimatedCalories = estimatedCalories;
            this.lemonJuiceTbsp = lemonJuiceTbsp;
        }
    }

    @NonNull
    public static PaneerYieldResult calculateHomemadePaneerYield(double milkLiters, boolean doubleToned) {
        double safeLiters = Math.max(0.25, Math.min(20.0, milkLiters));
        double gramsPerLiter = doubleToned ? 150.0 : 185.0;
        double proteinPer100g = doubleToned ? 21.0 : 18.0;
        double kcalPer100g = doubleToned ? 170.0 : 265.0;

        int yieldG = (int) Math.round(safeLiters * gramsPerLiter);
        double proteinG = (yieldG / 100.0) * proteinPer100g;
        int kcal = (int) Math.round((yieldG / 100.0) * kcalPer100g);
        int lemonTbsp = Math.max(1, (int) Math.ceil(safeLiters * 2.0));
        return new PaneerYieldResult(safeLiters, yieldG, proteinG, kcal, lemonTbsp);
    }

    // #30 Travel & Festival Protein Survival Kit
    @NonNull
    public static List<String> getTravelAndFestivalTips() {
        return Collections.unmodifiableList(Arrays.asList(
                "Pack single serve whey pouches + shaker bottle (add water or tetra pack toned milk).",
                "Carry roasted chana or dry roasted soya nuts (20 to 30 g protein per 100 g snack).",
                "At railway or highway stops: pick boiled eggs, buttermilk (chaas), or plain tandoori paneer/chicken.",
                "During festivals: anchor lunch and dinner with lean protein first before enjoying 1 mindful sweet.",
                "Hit daily step target (8k to 12k steps) when eating family feasts to ease digestion and glycogen use.",
                "Hydrate with 1 glass of water before every celebratory meal."
        ));
    }

    // #31 Street Food Craving Damage Control Guide
    public static final class StreetFoodSwap {
        public final String craving;
        public final String smarterOrder;
        public final int estimatedKcalSaved;

        public StreetFoodSwap(@NonNull String craving, @NonNull String smarterOrder, int estimatedKcalSaved) {
            this.craving = craving;
            this.smarterOrder = smarterOrder;
            this.estimatedKcalSaved = estimatedKcalSaved;
        }
    }

    @NonNull
    public static List<StreetFoodSwap> getStreetFoodSwaps() {
        return Collections.unmodifiableList(Arrays.asList(
                new StreetFoodSwap("Pani Puri", "Use suji/atta puris with boiled chana and sprouts stuffing, limit sweet chutney", 160),
                new StreetFoodSwap("Vada Pav", "Grilled paneer/egg pav or ask for zero extra butter + green chutney", 190),
                new StreetFoodSwap("Samosa Chaat", "Roasted chana or boiled black chana chaat with dahi and extra onions", 280),
                new StreetFoodSwap("Butter Chicken + Naan", "Tandoori chicken tikka + 2 dry tandoori rotis + mint chutney", 420),
                new StreetFoodSwap("Chole Bhature", "Chole with 2 phulkas or 1 stuffed paneer kulcha (skip deep fried bhature)", 380),
                new StreetFoodSwap("Momos", "Steamed chicken or veg momos instead of fried/tandoori mayo platters", 250),
                new StreetFoodSwap("Pav Bhaji", "Bhaji cooked with half butter + 2 lightly toasted whole wheat pavs", 240)
        ));
    }

    // #32 Gym Staple Supplement Checklist
    public static final class SupplementItem {
        public final String id;
        public final String label;
        public final String timingNote;

        public SupplementItem(@NonNull String id, @NonNull String label, @NonNull String timingNote) {
            this.id = id;
            this.label = label;
            this.timingNote = timingNote;
        }
    }

    @NonNull
    public static List<SupplementItem> getDefaultSupplements() {
        return Collections.unmodifiableList(Arrays.asList(
                new SupplementItem("creatine", "Creatine Monohydrate (3 to 5 g)", "Any time daily with water"),
                new SupplementItem("whey", "Whey / Plant Protein Scoop", "Post workout or to bridge daily protein gap"),
                new SupplementItem("omega3", "Omega 3 Fish / Flax Oil", "With lunch or dinner containing fats"),
                new SupplementItem("vit_d3", "Vitamin D3", "With your largest fat containing meal"),
                new SupplementItem("electrolytes", "Electrolytes / Rock Salt + Lemon", "Pre or intra workout during sweaty sessions")
        ));
    }

    public static void setSupplementDone(
            @NonNull Context context, @NonNull String dateKey, @NonNull String id, boolean done) {
        prefs(context).edit().putBoolean(KEY_SUPP_PREFIX + dateKey + "_" + id, done).apply();
    }

    public static boolean isSupplementDone(
            @NonNull Context context, @NonNull String dateKey, @NonNull String id) {
        return prefs(context).getBoolean(KEY_SUPP_PREFIX + dateKey + "_" + id, false);
    }

    // #33 Workout Adjusted Hydration Target
    public static final class HydrationPlan {
        public final double totalLiters;
        public final double baseLiters;
        public final double trainingBonusLiters;
        public final int glasses250ml;

        public HydrationPlan(double totalLiters, double baseLiters, double trainingBonusLiters, int glasses250ml) {
            this.totalLiters = totalLiters;
            this.baseLiters = baseLiters;
            this.trainingBonusLiters = trainingBonusLiters;
            this.glasses250ml = glasses250ml;
        }
    }

    @NonNull
    public static HydrationPlan calculateWorkoutHydration(
            double bodyweightKg, int workoutMinutes, boolean humidClimate) {
        double bw = Math.max(30.0, bodyweightKg);
        double baseMl = bw * 35.0;
        double workoutMl = Math.max(0, workoutMinutes) * (humidClimate ? 14.0 : 10.0);
        double totalMl = baseMl + workoutMl;
        int glasses = (int) Math.ceil(totalMl / 250.0);
        return new HydrationPlan(totalMl / 1000.0, baseMl / 1000.0, workoutMl / 1000.0, glasses);
    }

    // #34 Bodyweight 7 Day Moving Average Log
    public static final class WeightEntry {
        public final String isoDate;
        public final double weightKg;

        public WeightEntry(@NonNull String isoDate, double weightKg) {
            this.isoDate = isoDate;
            this.weightKg = weightKg;
        }
    }

    public static void logBodyweight(@NonNull Context context, @NonNull String isoDate, double weightKg) {
        if (weightKg < 25.0 || weightKg > 300.0) return;
        List<WeightEntry> list = new ArrayList<>(loadBodyweightLog(context));
        list.removeIf(e -> e.isoDate.equals(isoDate));
        list.add(new WeightEntry(isoDate, weightKg));
        list.sort(Comparator.comparing(e -> e.isoDate));
        while (list.size() > 90) {
            list.remove(0);
        }
        JSONArray arr = new JSONArray();
        try {
            for (WeightEntry e : list) {
                JSONObject o = new JSONObject();
                o.put("d", e.isoDate);
                o.put("w", e.weightKg);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(context).edit().putString(KEY_WEIGHT_LOG, arr.toString()).apply();
    }

    @NonNull
    public static List<WeightEntry> loadBodyweightLog(@NonNull Context context) {
        List<WeightEntry> out = new ArrayList<>();
        String raw = prefs(context).getString(KEY_WEIGHT_LOG, "");
        if (raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new WeightEntry(o.optString("d", ""), o.optDouble("w", 0.0)));
            }
        } catch (Exception ignored) {
        }
        out.sort(Comparator.comparing(e -> e.isoDate));
        return out;
    }

    public static double compute7DayMovingAverage(@Nullable List<WeightEntry> sortedLog) {
        if (sortedLog == null || sortedLog.isEmpty()) return 0.0;
        int start = Math.max(0, sortedLog.size() - 7);
        double sum = 0.0;
        int count = 0;
        for (int i = start; i < sortedLog.size(); i++) {
            double w = sortedLog.get(i).weightKg;
            if (w > 0) {
                sum += w;
                count++;
            }
        }
        return count > 0 ? sum / count : 0.0;
    }

    // #35 Offline Adaptive TDEE Estimator
    public static final class AdaptiveTdeeResult {
        public final int estimatedTdee;
        public final String summary;

        public AdaptiveTdeeResult(int estimatedTdee, @NonNull String summary) {
            this.estimatedTdee = estimatedTdee;
            this.summary = summary;
        }
    }

    @NonNull
    public static AdaptiveTdeeResult estimateAdaptiveTdee(
            double avgDailyIntakeKcal, double weeklyWeightChangeKg) {
        double dailyDeltaKcal = (weeklyWeightChangeKg * 7700.0) / 7.0;
        int tdee = (int) Math.max(1200, Math.round(avgDailyIntakeKcal - dailyDeltaKcal));
        String trend;
        if (weeklyWeightChangeKg < -0.1) trend = "cutting";
        else if (weeklyWeightChangeKg > 0.1) trend = "gaining";
        else trend = "maintaining";
        String summary = String.format(Locale.ROOT,
                "At %.0f kcal/day and %.2f kg/wk change (%s), estimated maintenance is ~%d kcal/day.",
                avgDailyIntakeKcal, weeklyWeightChangeKg, trend, tdee);
        return new AdaptiveTdeeResult(tdee, summary);
    }

    // #36 One Tap Lifter Grocery Staples Preset
    @NonNull
    public static List<String> getLifterGroceryStaples() {
        return Collections.unmodifiableList(Arrays.asList(
                "Soya chunks (200 g)",
                "Low fat paneer (400 g)",
                "Eggs (12 pack)",
                "Rolled oats (500 g)",
                "Hung curd / Greek yogurt (400 g)",
                "Roasted chana (250 g)",
                "Moong dal (500 g)",
                "Bananas (6 pcs)",
                "Natural peanut butter (350 g)",
                "Chicken breast or tofu (500 g)",
                "Mixed seasonal greens (500 g)",
                "Cooking oil spray (1 bottle)"
        ));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_TRACKING, Context.MODE_PRIVATE);
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static String safeLower(@Nullable String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
