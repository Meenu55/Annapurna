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
import java.util.List;
import java.util.Locale;

/**
 * Offline gym protein efficiency, upgrade, scaling, brand preset, and
 * cut/maintain/bulk/recomp planning engine (features 1 to 14).
 */
public final class GymProteinAndPhaseEngine {

    private static final String PREFS_GYM = "annapurna_gym_companion";
    private static final String KEY_BRAND_PRESETS = "brand_presets_v1";
    private static final String KEY_GOAL_PHASE = "goal_phase_v1";
    private static final String KEY_BODYWEIGHT_KG = "goal_bw_kg_v1";

    private GymProteinAndPhaseEngine() {
    }

    // #1 Protein per 100 kcal Efficiency Score
    public static final class EfficiencyScore {
        public final RecipeEntity recipe;
        public final double proteinPer100Kcal;
        public final String tier;

        public EfficiencyScore(@NonNull RecipeEntity recipe, double proteinPer100Kcal, @NonNull String tier) {
            this.recipe = recipe;
            this.proteinPer100Kcal = proteinPer100Kcal;
            this.tier = tier;
        }
    }

    @NonNull
    public static EfficiencyScore computeProteinEfficiency(@NonNull RecipeEntity recipe) {
        double kcal = parseNum(recipe.getCalories());
        double prot = parseNum(recipe.getProtein());
        double ratio = kcal > 0 ? (prot / kcal) * 100.0 : 0.0;
        String tier;
        if (ratio >= 10.0) tier = "Elite Lean";
        else if (ratio >= 7.0) tier = "High Protein";
        else if (ratio >= 4.0) tier = "Moderate";
        else tier = "Carb/Fat Heavy";
        return new EfficiencyScore(recipe, ratio, tier);
    }

    @NonNull
    public static List<EfficiencyScore> rankByProteinEfficiency(@Nullable List<RecipeEntity> vault) {
        List<EfficiencyScore> list = new ArrayList<>();
        if (vault == null) return list;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            if (parseNum(r.getCalories()) <= 0) continue;
            list.add(computeProteinEfficiency(r));
        }
        list.sort((a, b) -> Double.compare(b.proteinPer100Kcal, a.proteinPer100Kcal));
        return list;
    }

    // #2 Protein Cost per 10 g Calculator
    public static final class ProteinCostEntry {
        public final String itemName;
        public final double pricePerUnit;
        public final double proteinGramsPerUnit;
        public final double costPer10gProtein;

        public ProteinCostEntry(
                @NonNull String itemName,
                double pricePerUnit,
                double proteinGramsPerUnit,
                double costPer10gProtein) {
            this.itemName = itemName;
            this.pricePerUnit = pricePerUnit;
            this.proteinGramsPerUnit = proteinGramsPerUnit;
            this.costPer10gProtein = costPer10gProtein;
        }
    }

    @NonNull
    public static ProteinCostEntry computeProteinCostPer10g(
            @NonNull String itemName, double pricePerUnit, double proteinGramsPerUnit) {
        double cost = proteinGramsPerUnit > 0 ? (pricePerUnit / proteinGramsPerUnit) * 10.0 : 0.0;
        return new ProteinCostEntry(itemName, pricePerUnit, proteinGramsPerUnit, cost);
    }

    @NonNull
    public static List<ProteinCostEntry> getTypicalIndianProteinCosts() {
        List<ProteinCostEntry> items = Arrays.asList(
                computeProteinCostPer10g("Soya Chunks (100 g dry)", 18.0, 52.0),
                computeProteinCostPer10g("Boiled Eggs (2 eggs)", 16.0, 12.6),
                computeProteinCostPer10g("Toor/Moong Dal (100 g dry)", 16.0, 22.0),
                computeProteinCostPer10g("Chicken Breast (100 g raw)", 35.0, 22.5),
                computeProteinCostPer10g("Whey Protein (1 scoop 30 g)", 75.0, 24.0),
                computeProteinCostPer10g("Low Fat Paneer (100 g)", 48.0, 20.0),
                computeProteinCostPer10g("Hung Curd / Greek Yogurt (150 g)", 40.0, 15.0)
        );
        List<ProteinCostEntry> sorted = new ArrayList<>(items);
        sorted.sort(java.util.Comparator.comparingDouble(a -> a.costPer10gProtein));
        return sorted;
    }

    // #3 Leucine Trigger Estimator
    public static final class LeucineEstimate {
        public final double estimatedGrams;
        public final boolean triggersMps;
        public final String note;

        public LeucineEstimate(double estimatedGrams, boolean triggersMps, @NonNull String note) {
            this.estimatedGrams = estimatedGrams;
            this.triggersMps = triggersMps;
            this.note = note;
        }
    }

    @NonNull
    public static LeucineEstimate estimateLeucineTrigger(@Nullable RecipeEntity recipe) {
        if (recipe == null) {
            return new LeucineEstimate(0.0, false, "No recipe data available.");
        }
        double protein = parseNum(recipe.getProtein());
        String blob = safeLower(recipe.getName()) + " " + safeLower(recipe.getIngredients());
        double fraction = 0.072; // default legume/grain average
        if (blob.contains("whey")) fraction = 0.11;
        else if (containsAny(blob, Arrays.asList("milk", "paneer", "curd", "yogurt", "cheese"))) fraction = 0.095;
        else if (containsAny(blob, Arrays.asList("chicken", "egg", "fish", "prawn", "mutton"))) fraction = 0.085;
        else if (containsAny(blob, Arrays.asList("soy", "soya", "tofu"))) fraction = 0.08;

        double leu = protein * fraction;
        boolean hits = leu >= 2.5;
        String note = hits
                ? String.format(Locale.ROOT, "~%.1f g leucine: meets the 2.5 g muscle synthesis trigger.", leu)
                : String.format(Locale.ROOT, "~%.1f g leucine: add curd, egg whites, or whey to clear 2.5 g.", leu);
        return new LeucineEstimate(leu, hits, note);
    }

    // #4 Even Protein Distribution Checker
    public static final class DistributionReport {
        public final boolean balanced;
        public final double maxMealSharePercent;
        public final String advice;

        public DistributionReport(boolean balanced, double maxMealSharePercent, @NonNull String advice) {
            this.balanced = balanced;
            this.maxMealSharePercent = maxMealSharePercent;
            this.advice = advice;
        }
    }

    @NonNull
    public static DistributionReport auditProteinDistribution(
            double breakfastG, double lunchG, double snacksG, double dinnerG) {
        double b = Math.max(0, breakfastG);
        double l = Math.max(0, lunchG);
        double s = Math.max(0, snacksG);
        double d = Math.max(0, dinnerG);
        double total = b + l + s + d;
        if (total <= 0) {
            return new DistributionReport(false, 0, "Log or plan meals to check daily protein spread.");
        }
        double peak = Math.max(Math.max(b, l), Math.max(s, d));
        double share = (peak / total) * 100.0;
        boolean even = share <= 45.0 && b >= 15.0;
        String advice = even
                ? "Protein is well distributed across meals for steady recovery."
                : String.format(Locale.ROOT,
                "Peak meal holds %.0f%% of daily protein. Aim for 25 to 40 g per main meal.", share);
        return new DistributionReport(even, share, advice);
    }

    // #5 High Protein Upgrade Injector
    @NonNull
    public static List<String> suggestProteinUpgrades(@Nullable RecipeEntity recipe) {
        List<String> out = new ArrayList<>();
        if (recipe == null) return out;
        String blob = safeLower(recipe.getName()) + " " + safeLower(recipe.getCategory());
        if (containsAny(blob, Arrays.asList("poha", "upma", "dosa", "idli"))) {
            out.add("Add 50 g steamed soya granules (+26 g P, +170 kcal).");
            out.add("Serve with 2 boiled egg whites or 100 g hung curd (+7 to 10 g P).");
        } else if (containsAny(blob, Arrays.asList("oat", "porridge", "smoothie", "shake"))) {
            out.add("Stir in 1 scoop whey after cooling (+24 g P, +120 kcal).");
            out.add("Fold in 150 g Greek yogurt (+15 g P, +90 kcal).");
        } else if (containsAny(blob, Arrays.asList("dal", "khichdi", "rajma", "chole", "rice"))) {
            out.add("Top with 75 g crumbled low fat paneer (+15 g P, +145 kcal).");
            out.add("Pair with 1 bowl thick curd and roasted chana (+12 g P).");
        } else if (containsAny(blob, Arrays.asList("paratha", "roti", "wrap"))) {
            out.add("Stuff with 80 g grated low fat paneer or egg bhurji (+16 g P).");
        } else {
            out.add("Add 100 g low fat paneer, tofu, or 2 boiled eggs alongside (+13 to 20 g P).");
            out.add("Swap half the starch base with sprouted moong or boiled soya (+14 g P).");
        }
        return out;
    }

    // #6 Raw vs Cooked Weight Macro Switcher
    public static final class ScaledWeightResult {
        public final double cookedGrams;
        public final double rawGrams;
        public final String itemType;

        public ScaledWeightResult(double rawGrams, double cookedGrams, @NonNull String itemType) {
            this.rawGrams = rawGrams;
            this.cookedGrams = cookedGrams;
            this.itemType = itemType;
        }
    }

    @NonNull
    public static ScaledWeightResult convertRawCookedWeight(
            @NonNull String itemName, double inputGrams, boolean inputIsRaw) {
        double safeG = Math.max(0, inputGrams);
        String lower = safeLower(itemName);
        double factor = 1.0;
        String label = "Food";
        if (lower.contains("rice")) { factor = 2.8; label = "Rice"; }
        else if (lower.contains("dal") || lower.contains("lentil") || lower.contains("rajma") || lower.contains("chana")) { factor = 2.5; label = "Legumes"; }
        else if (lower.contains("oat")) { factor = 3.2; label = "Oats"; }
        else if (lower.contains("pasta")) { factor = 2.3; label = "Pasta"; }
        else if (lower.contains("chicken") || lower.contains("fish") || lower.contains("meat")) { factor = 0.75; label = "Lean Meat/Fish"; }
        else if (lower.contains("soya")) { factor = 3.0; label = "Soya Chunks"; }

        double raw = inputIsRaw ? safeG : (safeG / factor);
        double cooked = inputIsRaw ? (safeG * factor) : safeG;
        return new ScaledWeightResult(raw, cooked, label);
    }

    // #7 Custom Brand Scoop & Staple Presets
    public static final class BrandPreset {
        public final String label;
        public final double servingGrams;
        public final double calories;
        public final double protein;
        public final double carbs;
        public final double fats;

        public BrandPreset(
                @NonNull String label,
                double servingGrams,
                double calories,
                double protein,
                double carbs,
                double fats) {
            this.label = label;
            this.servingGrams = servingGrams;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
        }
    }

    public static void saveBrandPreset(@NonNull Context context, @NonNull BrandPreset preset) {
        List<BrandPreset> current = new ArrayList<>(loadBrandPresets(context));
        current.removeIf(p -> p.label.equalsIgnoreCase(preset.label));
        current.add(preset);
        JSONArray arr = new JSONArray();
        try {
            for (BrandPreset p : current) {
                JSONObject o = new JSONObject();
                o.put("label", p.label);
                o.put("g", p.servingGrams);
                o.put("kcal", p.calories);
                o.put("p", p.protein);
                o.put("c", p.carbs);
                o.put("f", p.fats);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(context).edit().putString(KEY_BRAND_PRESETS, arr.toString()).apply();
    }

    @NonNull
    public static List<BrandPreset> loadBrandPresets(@NonNull Context context) {
        List<BrandPreset> out = new ArrayList<>();
        String raw = prefs(context).getString(KEY_BRAND_PRESETS, "");
        if (raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new BrandPreset(
                        o.optString("label", "Preset"),
                        o.optDouble("g", 30),
                        o.optDouble("kcal", 120),
                        o.optDouble("p", 24),
                        o.optDouble("c", 3),
                        o.optDouble("f", 1.5)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    // #8 Goal Phase Toggle (Cut, Maintain, Bulk, Recomp)
    public enum GoalPhase {
        CUT, MAINTAIN, BULK, RECOMP
    }

    public static final class PhaseTargets {
        public final GoalPhase phase;
        public final int calories;
        public final int proteinG;
        public final int carbsG;
        public final int fatsG;

        public PhaseTargets(@NonNull GoalPhase phase, int calories, int proteinG, int carbsG, int fatsG) {
            this.phase = phase;
            this.calories = calories;
            this.proteinG = proteinG;
            this.carbsG = carbsG;
            this.fatsG = fatsG;
        }
    }

    public static void saveGoalPhase(@NonNull Context context, @NonNull GoalPhase phase, double bodyweightKg) {
        prefs(context).edit()
                .putString(KEY_GOAL_PHASE, phase.name())
                .putFloat(KEY_BODYWEIGHT_KG, (float) Math.max(30.0, bodyweightKg))
                .apply();
    }

    @NonNull
    public static GoalPhase loadGoalPhase(@NonNull Context context) {
        String name = prefs(context).getString(KEY_GOAL_PHASE, GoalPhase.MAINTAIN.name());
        try {
            return GoalPhase.valueOf(name);
        } catch (Exception ignored) {
            return GoalPhase.MAINTAIN;
        }
    }

    public static double loadBodyweightTargetKg(@NonNull Context context) {
        return Math.max(30.0, prefs(context).getFloat(KEY_BODYWEIGHT_KG, 70f));
    }

    @NonNull
    public static PhaseTargets computePhaseTargets(@NonNull GoalPhase phase, int maintenanceCalories, double bodyweightKg) {
        double bw = Math.max(30.0, bodyweightKg);
        int cal;
        double protMult;
        switch (phase) {
            case CUT:
                cal = Math.max(1200, maintenanceCalories - 400);
                protMult = 2.0;
                break;
            case BULK:
                cal = maintenanceCalories + 300;
                protMult = 1.7;
                break;
            case RECOMP:
                cal = maintenanceCalories;
                protMult = 2.0;
                break;
            case MAINTAIN:
            default:
                cal = maintenanceCalories;
                protMult = 1.6;
                break;
        }
        int prot = (int) Math.round(bw * protMult);
        int fats = (int) Math.round((cal * 0.25) / 9.0);
        int carbs = Math.max(40, (int) Math.round((cal - (prot * 4.0) - (fats * 9.0)) / 4.0));
        return new PhaseTargets(phase, cal, prot, carbs, fats);
    }

    // #9 Calorie Deficit Safety Guard
    @NonNull
    public static String evaluateDeficitSafety(int maintenanceKcal, int targetKcal, double bodyweightKg) {
        int deficit = maintenanceKcal - targetKcal;
        if (deficit <= 0) return "No deficit (maintenance or surplus phase).";
        double weeklyLossKg = (deficit * 7.0) / 7700.0;
        double pctPerWeek = (weeklyLossKg / Math.max(30.0, bodyweightKg)) * 100.0;
        if (targetKcal < 1200 || pctPerWeek > 1.0) {
            return String.format(Locale.ROOT,
                    "Aggressive deficit (%d kcal/day, ~%.1f%% bw/wk). Raise calories to protect muscle and energy.",
                    deficit, pctPerWeek);
        }
        return String.format(Locale.ROOT,
                "Sustainable deficit (%d kcal/day, ~%.2f kg/wk).", deficit, weeklyLossKg);
    }

    // #10 High Volume Low Calorie Filter
    @NonNull
    public static List<RecipeEntity> filterHighVolumeLowCalorie(@Nullable List<RecipeEntity> vault) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            double kcal = parseNum(r.getCalories());
            double weight = parseNum(r.getServingWeightGrams());
            double fiber = parseNum(r.getFiber());
            if (kcal > 0 && kcal <= 250 && (weight >= 150 || fiber >= 3)) {
                out.add(r);
            }
        }
        return out;
    }

    // #11 Refeed & High Carb Day Planner
    @NonNull
    public static PhaseTargets buildRefeedDayTargets(int maintenanceCalories, double bodyweightKg) {
        int prot = (int) Math.round(Math.max(30.0, bodyweightKg) * 1.8);
        int fats = (int) Math.round((maintenanceCalories * 0.18) / 9.0);
        int carbs = Math.max(100, (int) Math.round((maintenanceCalories - (prot * 4.0) - (fats * 9.0)) / 4.0));
        return new PhaseTargets(GoalPhase.MAINTAIN, maintenanceCalories, prot, carbs, fats);
    }

    // #12 Clean Bulk Surplus Boosters
    @NonNull
    public static List<String> getCleanBulkBoosters() {
        return Collections.unmodifiableList(Arrays.asList(
                "1 tbsp ghee over warm dal or rice (+120 kcal, 13 g fat)",
                "2 tbsp roasted peanut butter on toast (+190 kcal, 8 g protein)",
                "Banana, milk, oats & date shake (+420 kcal, 14 g protein)",
                "30 g almonds or walnuts post lunch (+180 kcal, 6 g protein)",
                "50 g roasted makhana tossed in 1 tsp ghee (+215 kcal)"
        ));
    }

    // #13 Weekly Rolling Calorie Banking
    public static final class CalorieBankReport {
        public final int weeklyBudget;
        public final int consumedSoFar;
        public final int remainingBudget;
        public final int suggestedPerRemainingDay;

        public CalorieBankReport(int weeklyBudget, int consumedSoFar, int remainingDays) {
            this.weeklyBudget = weeklyBudget;
            this.consumedSoFar = consumedSoFar;
            this.remainingBudget = weeklyBudget - consumedSoFar;
            this.suggestedPerRemainingDay = remainingDays > 0
                    ? Math.max(0, this.remainingBudget / remainingDays) : 0;
        }
    }

    @NonNull
    public static CalorieBankReport computeWeeklyCalorieBank(
            int dailyTargetKcal, List<Integer> loggedDaysCalories) {
        int loggedCount = loggedDaysCalories == null ? 0 : loggedDaysCalories.size();
        int sum = 0;
        if (loggedDaysCalories != null) {
            for (Integer c : loggedDaysCalories) {
                if (c != null) sum += Math.max(0, c);
            }
        }
        int remainingDays = Math.max(0, 7 - loggedCount);
        return new CalorieBankReport(dailyTargetKcal * 7, sum, remainingDays);
    }

    // #14 Macro Target Ring Progress Helper
    public static final class MacroRingState {
        public final int proteinPct;
        public final int carbsPct;
        public final int fatsPct;

        public MacroRingState(int proteinPct, int carbsPct, int fatsPct) {
            this.proteinPct = proteinPct;
            this.carbsPct = carbsPct;
            this.fatsPct = fatsPct;
        }
    }

    @NonNull
    public static MacroRingState computeRingProgress(
            double currentP, double currentC, double currentF, @NonNull PhaseTargets target) {
        int p = target.proteinG > 0 ? Math.min(100, (int) Math.round((currentP * 100.0) / target.proteinG)) : 0;
        int c = target.carbsG > 0 ? Math.min(100, (int) Math.round((currentC * 100.0) / target.carbsG)) : 0;
        int f = target.fatsG > 0 ? Math.min(100, (int) Math.round((currentF * 100.0) / target.fatsG)) : 0;
        return new MacroRingState(Math.max(0, p), Math.max(0, c), Math.max(0, f));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_GYM, Context.MODE_PRIVATE);
    }

    private static double parseNum(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return 0;
        StringBuilder sb = new StringBuilder();
        boolean started = false;
        boolean dot = false;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (Character.isDigit(ch)) {
                sb.append(ch);
                started = true;
            } else if (ch == '.' && started && !dot) {
                sb.append(ch);
                dot = true;
            } else if (started) break;
        }
        if (sb.length() == 0) return 0;
        try {
            return Double.parseDouble(sb.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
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
