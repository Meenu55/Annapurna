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
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline adaptive cooking engine covering personal speed calibration,
 * household spice tolerance tuning, hidden prep bottleneck detection,
 * cross recipe burner and oven conflict resolution, dense step splitting,
 * and ingredient substitution ripple hints.
 */
public final class AdaptiveCookingIntelligenceUtil {

    private static final String PREFS_NAME = "annapurna_smart_cooking";
    private static final String KEY_GLOBAL_RATIO = "global_speed_ratio";
    private static final String KEY_SPICE_FACTOR = "household_spice_factor";
    private static final String KEY_SPEED_PREFIX = "speed_recipe_";

    private static final Pattern HOURS_PATTERN =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:to\\s*\\d+(?:\\.\\d+)?\\s*)?(hour|hours|hr|hrs)\\b");
    private static final Pattern MINUTES_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:to\\s*\\d+\\s*)?(min|mins|minute|minutes)\\b");
    private static final Pattern OVEN_TEMP_C_PATTERN =
            Pattern.compile("(?:preheat|bake|roast|oven)[^.]{0,35}?(\\d{3})\\s*(?:°\\s*c|deg\\s*c|c\\b)");
    private static final Pattern OVEN_TEMP_F_PATTERN =
            Pattern.compile("(?:preheat|bake|roast|oven)[^.]{0,35}?(\\d{3})\\s*(?:°\\s*f|deg\\s*f|f\\b)");
    private static final Pattern CHILI_LINE_PATTERN =
            Pattern.compile("\\b(red chili|chilli|green chili|chili powder|kashmiri chili|cayenne|black pepper|lal mirch|hari mirch)\\b");

    private static final List<String> BOTTLENECK_VERBS = Arrays.asList(
            "overnight", "marinate", "soak", "chill", "refrigerate", "freeze",
            "proof", "rise", "ferment", "rest dough", "set in fridge"
    );

    private static final List<String> ACTION_SPLIT_CUES = Arrays.asList(
            " then ", " after that ", " next ", " meanwhile ", " finally ",
            "; ", ". add ", ". stir ", ". pour ", ". cook ", ". simmer ",
            ". garnish ", ". serve ", ". heat ", ". blend ", ". fry ", ". sauté ", ". saute "
    );

    private AdaptiveCookingIntelligenceUtil() {
    }

    /** Calibrated time estimate comparing listed minutes against the user's real history. */
    public static final class CalibrationSummary {
        public final int listedMinutes;
        public final int calibratedMinutes;
        public final double speedRatio;
        public final boolean personalized;

        public CalibrationSummary(int listedMinutes, int calibratedMinutes,
                                  double speedRatio, boolean personalized) {
            this.listedMinutes = Math.max(0, listedMinutes);
            this.calibratedMinutes = Math.max(0, calibratedMinutes);
            this.speedRatio = speedRatio;
            this.personalized = personalized;
        }
    }

    /** Records an actual completed cooking duration to refine future estimates. */
    public static void recordCookingDuration(
            @NonNull Context context, int recipeId, int listedMinutes, int actualMinutes) {
        if (listedMinutes <= 0 || actualMinutes <= 0) return;
        double ratio = Math.max(0.5, Math.min(2.5, actualMinutes / (double) listedMinutes));
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        double prevGlobal = Double.longBitsToDouble(
                prefs.getLong(KEY_GLOBAL_RATIO, Double.doubleToLongBits(1.0)));
        double newGlobal = (prevGlobal * 0.7) + (ratio * 0.3);

        String recipeKey = KEY_SPEED_PREFIX + recipeId;
        double newRecipeRatio = ratio;
        if (prefs.contains(recipeKey)) {
            double prevRecipe = Double.longBitsToDouble(
                    prefs.getLong(recipeKey, Double.doubleToLongBits(ratio)));
            newRecipeRatio = (prevRecipe * 0.5) + (ratio * 0.5);
        }

        prefs.edit()
                .putLong(KEY_GLOBAL_RATIO, Double.doubleToLongBits(newGlobal))
                .putLong(recipeKey, Double.doubleToLongBits(newRecipeRatio))
                .apply();
    }

    public static CalibrationSummary getCalibratedMinutes(
            @NonNull Context context, int recipeId, int listedMinutes) {
        int safeListed = Math.max(0, listedMinutes);
        if (safeListed == 0) {
            return new CalibrationSummary(0, 0, 1.0, false);
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String recipeKey = KEY_SPEED_PREFIX + recipeId;
        if (prefs.contains(recipeKey)) {
            double r = Double.longBitsToDouble(
                    prefs.getLong(recipeKey, Double.doubleToLongBits(1.0)));
            return new CalibrationSummary(safeListed, (int) Math.round(safeListed * r), r, true);
        }
        if (prefs.contains(KEY_GLOBAL_RATIO)) {
            double g = Double.longBitsToDouble(
                    prefs.getLong(KEY_GLOBAL_RATIO, Double.doubleToLongBits(1.0)));
            return new CalibrationSummary(safeListed, (int) Math.round(safeListed * g), g,
                    Math.abs(g - 1.0) >= 0.08);
        }
        return new CalibrationSummary(safeListed, safeListed, 1.0, false);
    }

    public static void recordSpicePreference(@NonNull Context context, double factor) {
        double clamped = Math.max(0.4, Math.min(1.8, factor));
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putLong(KEY_SPICE_FACTOR, Double.doubleToLongBits(clamped)).apply();
    }

    public static double getSpiceFactor(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return Double.longBitsToDouble(prefs.getLong(KEY_SPICE_FACTOR, Double.doubleToLongBits(1.0)));
    }

    /** Suggests chili and pepper adjustments tuned to a household spice tolerance factor. */
    public static List<String> suggestChiliAdjustments(
            @Nullable String ingredients, double spiceFactor) {
        if (ingredients == null || ingredients.trim().isEmpty() || Math.abs(spiceFactor - 1.0) < 0.08) {
            return Collections.emptyList();
        }
        String direction = spiceFactor < 1.0 ? "Reduce" : "Boost";
        int pct = (int) Math.round(Math.abs(spiceFactor - 1.0) * 100.0);
        List<String> hints = new ArrayList<>();
        for (String raw : ingredients.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (CHILI_LINE_PATTERN.matcher(line.toLowerCase(Locale.ROOT)).find()) {
                hints.add(String.format(Locale.ROOT,
                        "%s heat by ~%d%% (%.2fx): %s", direction, pct, spiceFactor, line));
            }
        }
        return hints;
    }

    /** Silent long running prep blocker detected inside ingredients or steps. */
    public static final class PrepBottleneck {
        public final String cue;
        public final int estimatedMinutes;
        public final String advice;

        public PrepBottleneck(String cue, int estimatedMinutes, String advice) {
            this.cue = cue;
            this.estimatedMinutes = estimatedMinutes;
            this.advice = advice;
        }
    }

    public static List<PrepBottleneck> detectPrepBottlenecks(@Nullable RecipeEntity recipe) {
        if (recipe == null) return Collections.emptyList();
        String text = (safe(recipe.getIngredients()) + "\n" + safe(recipe.getInstructions()));
        if (text.trim().isEmpty()) return Collections.emptyList();

        List<PrepBottleneck> found = new ArrayList<>();
        for (String rawLine : text.split("\\r?\\n")) {
            String low = rawLine.trim().toLowerCase(Locale.ROOT);
            if (low.isEmpty()) continue;
            for (String verb : BOTTLENECK_VERBS) {
                if (!low.contains(verb)) continue;
                int minutes = parseWaitMinutes(low, verb);
                if (minutes >= 30) {
                    String advice = minutes >= 120
                            ? String.format(Locale.ROOT, "Start %.1f hr earlier for %s.", minutes / 60.0, verb)
                            : String.format(Locale.ROOT, "Allow %d min lead time for %s.", minutes, verb);
                    found.add(new PrepBottleneck(verb, minutes, advice));
                    break;
                }
            }
        }
        return found;
    }

    private static int parseWaitMinutes(String line, String verb) {
        if (line.contains("overnight")) return 480;
        Matcher hm = HOURS_PATTERN.matcher(line);
        if (hm.find()) {
            try {
                return (int) Math.round(Double.parseDouble(hm.group(1)) * 60.0);
            } catch (NumberFormatException ignored) {
                // Fall through to default below.
            }
        }
        Matcher mm = MINUTES_PATTERN.matcher(line);
        if (mm.find()) {
            try {
                return Integer.parseInt(mm.group(1));
            } catch (NumberFormatException ignored) {
                // Fall through to default below.
            }
        }
        if ("marinate".equals(verb) || "soak".equals(verb) || "chill".equals(verb) || "proof".equals(verb)) {
            return 30;
        }
        if ("ferment".equals(verb)) return 480;
        return 0;
    }

    /** Multi dish kitchen scheduling conflict report. */
    public static final class KitchenConflictReport {
        public final boolean hasOvenConflict;
        public final boolean hasBurnerConflict;
        public final List<String> suggestions;

        public KitchenConflictReport(boolean hasOvenConflict, boolean hasBurnerConflict,
                                     List<String> suggestions) {
            this.hasOvenConflict = hasOvenConflict;
            this.hasBurnerConflict = hasBurnerConflict;
            this.suggestions = suggestions;
        }
    }

    public static KitchenConflictReport resolveKitchenConflicts(
            @Nullable List<RecipeEntity> dishes, int availableBurners) {
        if (dishes == null || dishes.size() < 2) {
            return new KitchenConflictReport(false, false, Collections.emptyList());
        }
        int safeBurners = Math.max(1, availableBurners);
        List<Integer> ovenTempsC = new ArrayList<>();
        List<String> ovenDishNames = new ArrayList<>();
        int burnerDishes = 0;

        for (RecipeEntity dish : dishes) {
            if (dish == null) continue;
            String text = (safe(dish.getInstructions()) + " " + safe(dish.getCookware()))
                    .toLowerCase(Locale.ROOT);
            int tempC = extractOvenTempC(text);
            if (tempC > 0) {
                ovenTempsC.add(tempC);
                ovenDishNames.add(safe(dish.getName()) + " (" + tempC + " C)");
            } else if (!text.contains("no cook") && !text.contains("blender only")) {
                burnerDishes++;
            }
        }

        List<String> suggestions = new ArrayList<>();
        boolean ovenConflict = false;
        if (ovenTempsC.size() >= 2) {
            int min = Collections.min(ovenTempsC);
            int max = Collections.max(ovenTempsC);
            if (max - min >= 20) {
                ovenConflict = true;
                suggestions.add("Oven temperature conflict: " + joinComma(ovenDishNames)
                        + ". Bake the lower temperature item first, rest covered, then raise heat for crisping.");
            }
        }

        boolean burnerConflict = burnerDishes > safeBurners;
        if (burnerConflict) {
            suggestions.add(String.format(Locale.ROOT,
                    "Burner load exceeds %d burners (%d active stovetop dishes). Start slow simmering curries or rice first and keep them covered while finishing quick sides.",
                    safeBurners, burnerDishes));
        }
        return new KitchenConflictReport(ovenConflict, burnerConflict, suggestions);
    }

    static int extractOvenTempC(String lowerText) {
        Matcher cm = OVEN_TEMP_C_PATTERN.matcher(lowerText);
        if (cm.find()) {
            try {
                int v = Integer.parseInt(cm.group(1));
                if (v >= 100 && v <= 260) return v;
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        Matcher fm = OVEN_TEMP_F_PATTERN.matcher(lowerText);
        if (fm.find()) {
            try {
                int f = Integer.parseInt(fm.group(1));
                if (f >= 200 && f <= 500) return (int) Math.round((f - 32) * 5.0 / 9.0);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    /** Splits dense paragraph instructions into clean bite sized Cooking Mode substeps. */
    public static List<String> splitDenseStep(@Nullable String rawStep) {
        if (rawStep == null) return Collections.emptyList();
        String trimmed = rawStep.trim();
        if (trimmed.isEmpty()) return Collections.emptyList();
        if (trimmed.length() < 95) {
            return Collections.singletonList(trimmed);
        }

        String working = trimmed.replaceAll("^(?:\\d+[.)]|step\\s+\\d+[:.])\\s*", "");
        List<String> parts = new ArrayList<>();
        String[] sentenceSplit = working.split("(?<=[.!;])\\s+");
        for (String s : sentenceSplit) {
            String clean = s.trim();
            if (clean.isEmpty()) continue;
            if (clean.length() > 110) {
                String[] clauseSplit = clean.split(",\\s+(?=then\\b|next\\b|add\\b|stir\\b|pour\\b|simmer\\b|garnish\\b|serve\\b)");
                for (String c : clauseSplit) {
                    if (!c.trim().isEmpty()) parts.add(capitalize(c.trim()));
                }
            } else {
                parts.add(capitalize(clean));
            }
        }
        if (parts.size() >= 2) {
            return parts;
        }
        for (String cue : ACTION_SPLIT_CUES) {
            int idx = working.toLowerCase(Locale.ROOT).indexOf(cue);
            if (idx > 25 && idx < working.length() - 20) {
                String first = working.substring(0, idx).trim();
                String rest = working.substring(idx + cue.length()).trim();
                return Arrays.asList(capitalize(first), capitalize(rest));
            }
        }
        return Collections.singletonList(trimmed);
    }

    /** Context aware cook time, moisture, and sweetness ripples for common substitutions. */
    public static List<String> getSubstitutionRippleHints(
            @Nullable String swapKey, @Nullable String stepText) {
        String key = safe(swapKey).toLowerCase(Locale.ROOT);
        String step = safe(stepText).toLowerCase(Locale.ROOT);
        List<String> hints = new ArrayList<>();
        if (key.contains("curd") || key.contains("yogurt")) {
            hints.add("Lower heat before adding curd and whisk smoothly so gravy does not split.");
            if (step.contains("boil") || step.contains("simmer")) {
                hints.add("Simmer gently 3 to 5 min less at high heat to preserve creamy tang.");
            }
        } else if (key.contains("jaggery")) {
            hints.add("Switch off flame or lower heat before dissolving jaggery in milk based dishes.");
            hints.add("Adds deeper caramel notes; cut added water slightly if using liquid jaggery.");
        } else if (key.contains("ragi") || key.contains("jowar") || key.contains("bajra")) {
            hints.add("Use warm water when kneading and rest dough 15 min for softer binding.");
            hints.add("Lower gluten means roll gently between parchment or slightly thicker discs.");
        } else if (key.contains("tofu")) {
            hints.add("Press tofu 15 min to remove excess water before searing or simmering.");
            hints.add("Add tofu in the final 4 min so cubes soak spice without crumbling.");
        } else if (key.contains("coconut milk")) {
            hints.add("Avoid rolling boils after pouring coconut milk to prevent separation.");
        } else if (key.contains("stevia") || key.contains("monk fruit")) {
            hints.add("Non sugar sweeteners reduce caramelization and browning in baked desserts.");
        }
        return hints;
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String joinComma(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }
}
