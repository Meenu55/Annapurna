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
import java.util.List;
import java.util.Locale;

/**
 * Offline workout fueling, carb cycling, meal prep batching, printable box
 * labels, cooked pot weight splitting, standalone macro blocks, oil spray mode,
 * and reheat friendliness engine (features 15 to 26).
 */
public final class GymFuelingAndPrepEngine {

    private static final String PREFS_PREP = "annapurna_gym_prep";
    private static final String KEY_DAY_TAG_PREFIX = "day_tag_";
    private static final String KEY_PREP_BLOCKS = "prep_blocks_v1";

    private GymFuelingAndPrepEngine() {
    }

    // #15 Training Day vs Rest Day Carb Cycling
    public enum DayTrainingTag {
        PUSH, PULL, LEGS, CARDIO, REST
    }

    public static void saveDayTrainingTag(
            @NonNull Context context, @NonNull String dayOfWeek, @NonNull DayTrainingTag tag) {
        prefs(context).edit().putString(KEY_DAY_TAG_PREFIX + safeLower(dayOfWeek), tag.name()).apply();
    }

    @NonNull
    public static DayTrainingTag loadDayTrainingTag(@NonNull Context context, @NonNull String dayOfWeek) {
        String val = prefs(context).getString(KEY_DAY_TAG_PREFIX + safeLower(dayOfWeek), DayTrainingTag.REST.name());
        try {
            return DayTrainingTag.valueOf(val);
        } catch (Exception ignored) {
            return DayTrainingTag.REST;
        }
    }

    @NonNull
    public static GymProteinAndPhaseEngine.PhaseTargets adjustTargetsForTrainingDay(
            @NonNull GymProteinAndPhaseEngine.PhaseTargets base, @NonNull DayTrainingTag tag) {
        int carbDelta;
        int fatDelta = 0;
        switch (tag) {
            case LEGS:
            case CARDIO:
                carbDelta = 50;
                fatDelta = -8;
                break;
            case PUSH:
            case PULL:
                carbDelta = 20;
                break;
            case REST:
            default:
                carbDelta = -30;
                fatDelta = 5;
                break;
        }
        int carbs = Math.max(40, base.carbsG + carbDelta);
        int fats = Math.max(30, base.fatsG + fatDelta);
        int kcal = (base.proteinG * 4) + (carbs * 4) + (fats * 9);
        return new GymProteinAndPhaseEngine.PhaseTargets(base.phase, kcal, base.proteinG, carbs, fats);
    }

    // #16 Pre Workout Meal Window Finder
    @NonNull
    public static List<RecipeEntity> findPreWorkoutMeals(
            @Nullable List<RecipeEntity> vault, int minutesBeforeWorkout) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            double carbs = parseNum(r.getCarbs());
            double fats = parseNum(r.getFats());
            double fiber = parseNum(r.getFiber());
            String lower = safeLower(r.getName());
            if (minutesBeforeWorkout <= 45) {
                if (fats <= 6 && fiber <= 4 && (carbs >= 15 || containsAny(lower, Arrays.asList("coffee", "banana", "date", "shikanji")))) {
                    out.add(r);
                }
            } else if (minutesBeforeWorkout <= 105) {
                if (carbs >= 25 && fats <= 12 && fiber <= 6) {
                    out.add(r);
                }
            } else {
                if (carbs >= 30 && parseNum(r.getProtein()) >= 12) {
                    out.add(r);
                }
            }
        }
        return out;
    }

    // #17 Post Workout Recovery Recommender
    @NonNull
    public static List<RecipeEntity> findPostWorkoutMeals(@Nullable List<RecipeEntity> vault) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            if (parseNum(r.getProtein()) >= 14 && parseNum(r.getCarbs()) >= 12) {
                out.add(r);
            }
        }
        out.sort((a, b) -> Double.compare(parseNum(b.getProtein()), parseNum(a.getProtein())));
        return out;
    }

    // #18 Pre Bed Slow Protein Suggestions
    @NonNull
    public static List<RecipeEntity> findPreBedProteinMeals(@Nullable List<RecipeEntity> vault) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (r == null) continue;
            String blob = safeLower(r.getName()) + " " + safeLower(r.getIngredients());
            boolean caseinCue = containsAny(blob, Arrays.asList("paneer", "curd", "milk", "dahi", "raita", "cottage cheese"));
            if (caseinCue && parseNum(r.getSugar()) <= 10 && !blob.contains("chili")) {
                out.add(r);
            }
        }
        return out;
    }

    // #19 Fasted Morning Training Helper
    @NonNull
    public static String buildFastedTrainingGuide(double bodyweightKg) {
        int waterMl = (int) Math.round(Math.max(40, bodyweightKg) * 7.0);
        return String.format(Locale.ROOT,
                "Before session: %d ml water + pinch of rock salt (black coffee optional).\n"
                        + "First meal anchor: aim for 25 to 35 g protein within 60 minutes after lifting.",
                waterMl);
    }

    // #20 Endurance Electrolyte & Carb Prep Card
    @NonNull
    public static String buildEnduranceElectrolyteCard(int minutesDuration) {
        if (minutesDuration >= 90) {
            return "Long session (90+ min): 750 ml water + 1/4 tsp salt + 2 tbsp sugar/jaggery + 1 lemon juice. "
                    + "Pre load rice, poha, or pasta 2 to 3 hours before start.";
        }
        return "Moderate session (45 to 90 min): 500 ml water + pinch of salt + 1 tbsp honey/jaggery + half lemon.";
    }

    // #21 Sunday 5 Box Batch Calculator
    public static final class BatchBoxPlan {
        public final int boxCount;
        public final String scaledIngredients;
        public final int kcalPerBox;
        public final double proteinPerBox;
        public final double carbsPerBox;
        public final double fatsPerBox;

        public BatchBoxPlan(
                int boxCount,
                @NonNull String scaledIngredients,
                int kcalPerBox,
                double proteinPerBox,
                double carbsPerBox,
                double fatsPerBox) {
            this.boxCount = boxCount;
            this.scaledIngredients = scaledIngredients;
            this.kcalPerBox = kcalPerBox;
            this.proteinPerBox = proteinPerBox;
            this.carbsPerBox = carbsPerBox;
            this.fatsPerBox = fatsPerBox;
        }
    }

    @NonNull
    public static BatchBoxPlan calculateBatchPrepBoxes(@NonNull RecipeEntity recipe, int boxes) {
        int safeBoxes = Math.max(1, Math.min(14, boxes));
        int baseServings = Math.max(1, recipe.getServings());
        String scaled = RecipeScalerUtil.formatIngredientsForClipboard(
                recipe.getIngredients(), baseServings, safeBoxes, false);
        return new BatchBoxPlan(
                safeBoxes,
                scaled,
                (int) Math.round(parseNum(recipe.getCalories())),
                parseNum(recipe.getProtein()),
                parseNum(recipe.getCarbs()),
                parseNum(recipe.getFats()));
    }

    // #22 Printable Prep Box Labels (HTML Grid)
    @NonNull
    public static String buildPrintableBoxLabelsHtml(
            @NonNull String dishName,
            @NonNull BatchBoxPlan plan,
            @NonNull String cookedDate,
            @NonNull String bestBeforeDate) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family:sans-serif;'>");
        for (int i = 1; i <= plan.boxCount; i++) {
            sb.append("<div style='border:1px dashed #666;padding:10px;margin:6px;display:inline-block;width:220px;'>")
                    .append("<b>").append(escapeHtml(dishName)).append(" (Box ").append(i).append("/").append(plan.boxCount).append(")</b><br/>")
                    .append(String.format(Locale.ROOT, "%d kcal | %.0fg P | %.0fg C | %.0fg F<br/>",
                            plan.kcalPerBox, plan.proteinPerBox, plan.carbsPerBox, plan.fatsPerBox))
                    .append("<small>Cooked: ").append(escapeHtml(cookedDate))
                    .append(" | Best by: ").append(escapeHtml(bestBeforeDate)).append("</small>")
                    .append("</div>");
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    // #23 Macro Exact Pot Weight Splitter
    public static final class PortionMacros {
        public final double portionGrams;
        public final int calories;
        public final double protein;
        public final double carbs;
        public final double fats;

        public PortionMacros(double portionGrams, int calories, double protein, double carbs, double fats) {
            this.portionGrams = portionGrams;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fats = fats;
        }
    }

    @NonNull
    public static PortionMacros splitCookedPotMacros(
            double totalPotKcal, double totalPotP, double totalPotC, double totalPotF,
            double totalCookedGrams, double portionGrams) {
        double ratio = totalCookedGrams > 0 ? Math.max(0, portionGrams) / totalCookedGrams : 0.0;
        return new PortionMacros(
                portionGrams,
                (int) Math.round(totalPotKcal * ratio),
                totalPotP * ratio,
                totalPotC * ratio,
                totalPotF * ratio);
    }

    // #24 Standalone Prep Building Blocks
    public static final class PrepBlock {
        public final String name;
        public final double kcalPer100g;
        public final double proteinPer100g;
        public final double carbsPer100g;
        public final double fatsPer100g;

        public PrepBlock(
                @NonNull String name,
                double kcalPer100g,
                double proteinPer100g,
                double carbsPer100g,
                double fatsPer100g) {
            this.name = name;
            this.kcalPer100g = kcalPer100g;
            this.proteinPer100g = proteinPer100g;
            this.carbsPer100g = carbsPer100g;
            this.fatsPer100g = fatsPer100g;
        }
    }

    public static void savePrepBlock(@NonNull Context context, @NonNull PrepBlock block) {
        List<PrepBlock> list = new ArrayList<>(loadPrepBlocks(context));
        list.removeIf(b -> b.name.equalsIgnoreCase(block.name));
        list.add(block);
        JSONArray arr = new JSONArray();
        try {
            for (PrepBlock b : list) {
                JSONObject o = new JSONObject();
                o.put("name", b.name);
                o.put("k", b.kcalPer100g);
                o.put("p", b.proteinPer100g);
                o.put("c", b.carbsPer100g);
                o.put("f", b.fatsPer100g);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(context).edit().putString(KEY_PREP_BLOCKS, arr.toString()).apply();
    }

    @NonNull
    public static List<PrepBlock> loadPrepBlocks(@NonNull Context context) {
        List<PrepBlock> out = new ArrayList<>();
        String raw = prefs(context).getString(KEY_PREP_BLOCKS, "");
        if (raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new PrepBlock(
                        o.optString("name", "Staple"),
                        o.optDouble("k", 130),
                        o.optDouble("p", 3),
                        o.optDouble("c", 28),
                        o.optDouble("f", 0.5)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    @NonNull
    public static PortionMacros buildBowlMacros(@NonNull List<PrepBlock> blocks, @NonNull List<Double> grams) {
        double totG = 0, k = 0, p = 0, c = 0, f = 0;
        int n = Math.min(blocks.size(), grams.size());
        for (int i = 0; i < n; i++) {
            PrepBlock b = blocks.get(i);
            double g = Math.max(0, grams.get(i));
            double mult = g / 100.0;
            totG += g;
            k += b.kcalPer100g * mult;
            p += b.proteinPer100g * mult;
            c += b.carbsPer100g * mult;
            f += b.fatsPer100g * mult;
        }
        return new PortionMacros(totG, (int) Math.round(k), p, c, f);
    }

    // #25 Oil Spray Mode Toggle
    public static final class OilSprayResult {
        public final int originalKcal;
        public final int sprayModeKcal;
        public final int savedKcal;
        public final String note;

        public OilSprayResult(int originalKcal, int sprayModeKcal, int savedKcal, @NonNull String note) {
            this.originalKcal = originalKcal;
            this.sprayModeKcal = sprayModeKcal;
            this.savedKcal = savedKcal;
            this.note = note;
        }
    }

    @NonNull
    public static OilSprayResult applyOilSprayMode(@Nullable RecipeEntity recipe, int oilTablespoons) {
        int baseKcal = recipe != null ? (int) Math.round(parseNum(recipe.getCalories())) : 0;
        int servings = recipe != null ? Math.max(1, recipe.getServings()) : 1;
        int safeTbsp = Math.max(0, oilTablespoons);
        int oilSavedTotal = safeTbsp * 105; // ~120 kcal tbsp minus ~15 kcal 2s spray
        int savedPerServing = Math.round(oilSavedTotal / (float) servings);
        int adjusted = Math.max(0, baseKcal - savedPerServing);
        String note = String.format(Locale.ROOT,
                "Spray mode swaps %d tbsp oil for cooking spray, saving ~%d kcal per serving.",
                safeTbsp, savedPerServing);
        return new OilSprayResult(baseKcal, adjusted, savedPerServing, note);
    }

    // #26 Office & Gym Reheat Friendly Filter
    public static boolean isReheatFriendly(@Nullable RecipeEntity recipe) {
        if (recipe == null) return false;
        String blob = safeLower(recipe.getName()) + " " + safeLower(recipe.getCategory());
        if (containsAny(blob, Arrays.asList("dosa", "papad", "fry", "pakora", "poori", "chaat", "omelette", "salad"))) {
            return false;
        }
        return containsAny(blob, Arrays.asList("curry", "dal", "rice", "biryani", "pulao", "khichdi", "rajma", "chole", "keema", "sabzi", "bhurji", "paneer"));
    }

    @NonNull
    public static List<RecipeEntity> filterReheatFriendlyMeals(@Nullable List<RecipeEntity> vault) {
        List<RecipeEntity> out = new ArrayList<>();
        if (vault == null) return out;
        for (RecipeEntity r : vault) {
            if (isReheatFriendly(r)) out.add(r);
        }
        return out;
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_PREP, Context.MODE_PRIVATE);
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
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
