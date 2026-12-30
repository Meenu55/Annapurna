// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline personalized nutrition and habit engine covering freeform meal note
 * parsing into macros, 30 day taste drift and craving radar, satiety and
 * relative glycemic load estimation, sodium and hidden oil spotting,
 * household member preference profiles, and meal based hydration pacing.
 */
public final class SmartNutritionAndHabitsEngine {

    private static final String PREFS_PROFILES = "annapurna_household_profiles";
    private static final String KEY_PROFILES_JSON = "profiles_v1";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final Map<String, double[]> QUICK_FOOD_MACROS = new HashMap<>();
    static {
        // {kcal, protein, carbs, fats, fiber} per typical piece or serving
        QUICK_FOOD_MACROS.put("roti", new double[]{110, 3.5, 21, 1.5, 2.5});
        QUICK_FOOD_MACROS.put("chapati", new double[]{110, 3.5, 21, 1.5, 2.5});
        QUICK_FOOD_MACROS.put("paratha", new double[]{240, 5.5, 32, 10, 3.0});
        QUICK_FOOD_MACROS.put("aloo paratha", new double[]{290, 6.5, 39, 12, 3.5});
        QUICK_FOOD_MACROS.put("idli", new double[]{58, 2.0, 12, 0.3, 0.8});
        QUICK_FOOD_MACROS.put("dosa", new double[]{168, 4.0, 29, 3.8, 1.5});
        QUICK_FOOD_MACROS.put("poha", new double[]{250, 5.0, 44, 6.0, 2.5});
        QUICK_FOOD_MACROS.put("curd", new double[]{98, 5.5, 6.0, 5.5, 0.0});
        QUICK_FOOD_MACROS.put("dahi", new double[]{98, 5.5, 6.0, 5.5, 0.0});
        QUICK_FOOD_MACROS.put("dal", new double[]{180, 10.0, 26, 4.0, 6.0});
        QUICK_FOOD_MACROS.put("rice", new double[]{205, 4.2, 45, 0.4, 0.6});
        QUICK_FOOD_MACROS.put("egg", new double[]{78, 6.3, 0.6, 5.3, 0.0});
        QUICK_FOOD_MACROS.put("banana", new double[]{105, 1.3, 27, 0.4, 3.0});
        QUICK_FOOD_MACROS.put("chai", new double[]{85, 2.0, 12, 3.0, 0.0});
        QUICK_FOOD_MACROS.put("coffee", new double[]{95, 3.0, 12, 3.5, 0.0});
    }

    private static final List<String> HIGH_SODIUM_BOOSTERS = Arrays.asList(
            "soy sauce", "soya sauce", "achar", "pickle", "chaat masala", "papad",
            "instant", "stock cube", "bouillon", "msg", "processed cheese", "black salt",
            "kala namak", "ketchup", "mayonnaise", "packaged"
    );

    private static final List<String> OIL_STAGE_CUES = Arrays.asList(
            "deep fry", "shallow fry", "tadka", "temper", "marinate with oil",
            "drizzle oil", "drizzle ghee", "brush ghee", "brush butter", "saute in oil",
            "heat oil", "heat ghee", "add ghee", "add butter"
    );

    private SmartNutritionAndHabitsEngine() {
    }

    // ------------------------------------------------------------------
    // #17 Freeform Meal Note to Pantry and Macro Log
    // ------------------------------------------------------------------

    public static final class LoggedMealEstimate {
        public final List<String> matchedItems;
        public final int totalCalories;
        public final double totalProtein;
        public final double totalCarbs;
        public final double totalFats;
        public final double totalFiber;

        public LoggedMealEstimate(
                @NonNull List<String> matchedItems,
                int totalCalories,
                double totalProtein,
                double totalCarbs,
                double totalFats,
                double totalFiber) {
            this.matchedItems = matchedItems;
            this.totalCalories = totalCalories;
            this.totalProtein = totalProtein;
            this.totalCarbs = totalCarbs;
            this.totalFats = totalFats;
            this.totalFiber = totalFiber;
        }
    }

    @NonNull
    public static LoggedMealEstimate parseAndLogMealNote(
            @Nullable String note, @Nullable List<RecipeEntity> vault) {
        List<String> matched = new ArrayList<>();
        if (note == null || note.trim().isEmpty()) {
            return new LoggedMealEstimate(matched, 0, 0, 0, 0, 0);
        }
        String lower = note.toLowerCase(Locale.ROOT);
        double kcal = 0;
        double prot = 0;
        double carbs = 0;
        double fats = 0;
        double fib = 0;

        // First match saved vault recipes (highest accuracy for home cooked meals).
        String remaining = lower;
        if (vault != null) {
            for (RecipeEntity r : vault) {
                if (r == null || r.getName() == null) continue;
                String rName = r.getName().trim().toLowerCase(Locale.ROOT);
                if (rName.length() < 3) continue;
                int idx = remaining.indexOf(rName);
                if (idx >= 0) {
                    int qty = extractPrecedingCount(remaining, idx);
                    double rk = parseDouble(r.getCalories());
                    double rp = parseDouble(r.getProtein());
                    double rc = parseDouble(r.getCarbs());
                    double rf = parseDouble(r.getFats());
                    double rfib = parseDouble(r.getFiber());
                    if (rk > 0) {
                        kcal += rk * qty;
                        prot += rp * qty;
                        carbs += rc * qty;
                        fats += rf * qty;
                        fib += rfib * qty;
                        matched.add(qty + "x " + r.getName() + " (vault)");
                        remaining = remaining.replace(rName, " ");
                    }
                }
            }
        }

        // Next fall back to offline Indian staples table.
        List<String> keys = new ArrayList<>(QUICK_FOOD_MACROS.keySet());
        keys.sort((a, b) -> Integer.compare(b.length(), a.length()));
        for (String key : keys) {
            int idx = remaining.indexOf(key);
            if (idx >= 0 && isWordBounded(remaining, idx, key.length())) {
                int qty = extractPrecedingCount(remaining, idx);
                double[] m = QUICK_FOOD_MACROS.get(key);
                if (m != null) {
                    kcal += m[0] * qty;
                    prot += m[1] * qty;
                    carbs += m[2] * qty;
                    fats += m[3] * qty;
                    fib += m[4] * qty;
                    matched.add(qty + "x " + key);
                    remaining = remaining.replace(key, " ");
                }
            }
        }

        return new LoggedMealEstimate(matched, (int) Math.round(kcal), prot, carbs, fats, fib);
    }

    private static int extractPrecedingCount(String text, int startIdx) {
        int end = startIdx - 1;
        while (end >= 0 && Character.isWhitespace(text.charAt(end))) {
            end--;
        }
        if (end < 0) return 1;
        int beg = end;
        while (beg >= 0 && Character.isDigit(text.charAt(beg))) {
            beg--;
        }
        if (beg < end) {
            try {
                int v = Integer.parseInt(text.substring(beg + 1, end + 1));
                return Math.max(1, Math.min(12, v));
            } catch (NumberFormatException ignored) {
                return 1;
            }
        }
        // Handle tiny spoken words before item.
        String prefix = text.substring(Math.max(0, end - 5), end + 1).trim();
        if (prefix.endsWith("two") || prefix.endsWith("do")) return 2;
        if (prefix.endsWith("three")) return 3;
        if (prefix.endsWith("four")) return 4;
        return 1;
    }

    private static boolean isWordBounded(String s, int start, int len) {
        boolean leftOk = start == 0 || !Character.isLetterOrDigit(s.charAt(start - 1));
        int end = start + len;
        boolean rightOk = end >= s.length() || !Character.isLetterOrDigit(s.charAt(end));
        return leftOk && rightOk;
    }

    // ------------------------------------------------------------------
    // #18 Taste Drift and Craving Radar
    // ------------------------------------------------------------------

    public static final class TasteDriftReport {
        public final String dominantCategory;
        public final int dominantCount;
        public final String suggestion;
        public final List<RecipeEntity> forgottenFavorites;

        public TasteDriftReport(
                @NonNull String dominantCategory,
                int dominantCount,
                @NonNull String suggestion,
                @NonNull List<RecipeEntity> forgottenFavorites) {
            this.dominantCategory = dominantCategory;
            this.dominantCount = dominantCount;
            this.suggestion = suggestion;
            this.forgottenFavorites = forgottenFavorites;
        }
    }

    @NonNull
    public static TasteDriftReport analyzeTasteDrift(
            @Nullable List<RecipeEntity> vault, long nowMillis) {
        if (vault == null || vault.isEmpty()) {
            return new TasteDriftReport("None", 0,
                    "Cook a few saved recipes to unlock personalized taste drift insights.",
                    Collections.emptyList());
        }
        long thirtyDaysAgo = nowMillis - (30L * DAY_MS);
        long sixtyDaysAgo = nowMillis - (60L * DAY_MS);

        Map<String, Integer> recentCats = new HashMap<>();
        List<RecipeEntity> forgotten = new ArrayList<>();
        int totalRecent = 0;

        for (RecipeEntity r : vault) {
            if (r == null) continue;
            long last = r.getLastCookedAtMillis();
            if (last >= thirtyDaysAgo && last > 0) {
                String cat = safe(r.getCategory()).trim();
                if (cat.isEmpty()) cat = "General";
                recentCats.put(cat, valueOrZero(recentCats, cat) + Math.max(1, r.getCookCount()));
                totalRecent++;
            } else if (r.isFavorite() && (last == 0 || last < sixtyDaysAgo)) {
                forgotten.add(r);
            }
        }

        String topCat = "Balanced";
        int topCount = 0;
        for (Map.Entry<String, Integer> e : recentCats.entrySet()) {
            if (e.getValue() > topCount) {
                topCount = e.getValue();
                topCat = e.getKey();
            }
        }

        String suggestion;
        if (totalRecent == 0) {
            suggestion = "No recent cooking logs in the past 30 days. Revisit a saved favorite tonight!";
        } else if (recentCats.size() == 1) {
            suggestion = String.format(Locale.ROOT,
                    "You have cooked mostly %s lately. Try a soup, salad, or South Indian dish for contrast.",
                    topCat);
        } else {
            suggestion = String.format(Locale.ROOT,
                    "Top recent theme: %s (%d cooks). Nice variety across %d categories!",
                    topCat, topCount, recentCats.size());
        }
        if (forgotten.size() > 3) {
            forgotten = new ArrayList<>(forgotten.subList(0, 3));
        }
        return new TasteDriftReport(topCat, topCount, suggestion, forgotten);
    }

    // ------------------------------------------------------------------
    // #19 Estimated Satiety and Glycemic Load Indicator
    // ------------------------------------------------------------------

    public static final class SatietyAndGlycemicEstimate {
        public final int satietyScore;
        public final String glycemicLoadBadge;
        public final String explanation;

        public SatietyAndGlycemicEstimate(
                int satietyScore,
                @NonNull String glycemicLoadBadge,
                @NonNull String explanation) {
            this.satietyScore = satietyScore;
            this.glycemicLoadBadge = glycemicLoadBadge;
            this.explanation = explanation;
        }
    }

    @NonNull
    public static SatietyAndGlycemicEstimate estimateSatietyAndGlycemicLoad(@Nullable RecipeEntity recipe) {
        if (recipe == null) {
            return new SatietyAndGlycemicEstimate(50, "Unknown", "No recipe data available.");
        }
        double prot = parseDouble(recipe.getProtein());
        double fiber = parseDouble(recipe.getFiber());
        double carbs = parseDouble(recipe.getCarbs());
        double fats = parseDouble(recipe.getFats());
        String blob = safeLower(recipe.getName()) + " " + safeLower(recipe.getIngredients());

        double rawSatiety = 30.0 + (prot * 1.9) + (fiber * 4.0) + (fats * 0.6) - (carbs * 0.25);
        int satiety = Math.max(10, Math.min(100, (int) Math.round(rawSatiety)));

        boolean refined = containsAny(blob, Arrays.asList("maida", "white rice", "sugar", "pastry", "noodle", "white bread"));
        boolean whole = containsAny(blob, Arrays.asList("ragi", "jowar", "bajra", "millet", "oats", "dal", "lentil", "chickpea", "whole wheat"));

        double glIndex = Math.max(0, carbs - fiber) * (refined ? 0.65 : (whole ? 0.35 : 0.48));
        String badge;
        if (glIndex < 11) {
            badge = "Low GL";
        } else if (glIndex < 20) {
            badge = "Medium GL";
        } else {
            badge = "High GL";
        }

        String explanation = String.format(Locale.ROOT,
                "Satiety %d/100 (%s). Protein %.0fg, fiber %.0fg, net carbs ~%.0fg.",
                satiety, badge, prot, fiber, Math.max(0, carbs - fiber));
        return new SatietyAndGlycemicEstimate(satiety, badge, explanation);
    }

    // ------------------------------------------------------------------
    // #20 Sodium and Hidden Oil Spotter
    // ------------------------------------------------------------------

    public static final class SodiumAndOilReport {
        public final List<String> sodiumBoosters;
        public final List<String> oilStages;
        public final String lighterTip;

        public SodiumAndOilReport(
                @NonNull List<String> sodiumBoosters,
                @NonNull List<String> oilStages,
                @NonNull String lighterTip) {
            this.sodiumBoosters = sodiumBoosters;
            this.oilStages = oilStages;
            this.lighterTip = lighterTip;
        }
    }

    @NonNull
    public static SodiumAndOilReport spotSodiumAndHiddenOil(@Nullable RecipeEntity recipe) {
        List<String> sodiumHits = new ArrayList<>();
        List<String> oilHits = new ArrayList<>();
        if (recipe == null) {
            return new SodiumAndOilReport(sodiumHits, oilHits, "No recipe data available.");
        }
        String ing = safeLower(recipe.getIngredients());
        String steps = safeLower(recipe.getInstructions());
        for (String s : HIGH_SODIUM_BOOSTERS) {
            if (ing.contains(s) || steps.contains(s)) {
                sodiumHits.add(s);
            }
        }
        for (String o : OIL_STAGE_CUES) {
            if (steps.contains(o)) {
                oilHits.add(o);
            }
        }

        String tip;
        if (!sodiumHits.isEmpty() && oilHits.size() >= 2) {
            tip = "Halve salty boosters and skip one finishing oil stage; add lemon juice for brightness.";
        } else if (!sodiumHits.isEmpty()) {
            tip = "Watch hidden salt from " + sodiumHits.get(0) + "; taste before salting the main gravy.";
        } else if (oilHits.size() >= 2) {
            tip = "Multiple fat stages detected; try dry roasting or air frying one stage to save ~90 kcal.";
        } else {
            tip = "Balanced oil and sodium cues detected across this recipe.";
        }
        return new SodiumAndOilReport(sodiumHits, oilHits, tip);
    }

    // ------------------------------------------------------------------
    // #21 Household Member Preference Profiles
    // ------------------------------------------------------------------

    public static final class MemberProfile {
        public final String name;
        public final boolean mildSpice;
        public final boolean lowSodium;
        public final boolean highProtein;
        public final boolean diabeticFriendly;

        public MemberProfile(
                @NonNull String name,
                boolean mildSpice,
                boolean lowSodium,
                boolean highProtein,
                boolean diabeticFriendly) {
            this.name = name;
            this.mildSpice = mildSpice;
            this.lowSodium = lowSodium;
            this.highProtein = highProtein;
            this.diabeticFriendly = diabeticFriendly;
        }
    }

    public static void saveHouseholdProfiles(
            @NonNull Context context, @NonNull List<MemberProfile> profiles) {
        JSONArray arr = new JSONArray();
        try {
            for (MemberProfile p : profiles) {
                JSONObject o = new JSONObject();
                o.put("name", p.name);
                o.put("mild", p.mildSpice);
                o.put("lowSodium", p.lowSodium);
                o.put("highProtein", p.highProtein);
                o.put("diabetic", p.diabeticFriendly);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        context.getSharedPreferences(PREFS_PROFILES, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PROFILES_JSON, arr.toString())
                .apply();
    }

    @NonNull
    public static List<MemberProfile> loadHouseholdProfiles(@NonNull Context context) {
        List<MemberProfile> out = new ArrayList<>();
        String raw = context.getSharedPreferences(PREFS_PROFILES, Context.MODE_PRIVATE)
                .getString(KEY_PROFILES_JSON, "");
        if (raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new MemberProfile(
                        o.optString("name", "Member"),
                        o.optBoolean("mild", false),
                        o.optBoolean("lowSodium", false),
                        o.optBoolean("highProtein", false),
                        o.optBoolean("diabetic", false)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    @NonNull
    public static List<String> annotateRecipeForProfiles(
            @Nullable RecipeEntity recipe, @Nullable List<MemberProfile> profiles) {
        List<String> notes = new ArrayList<>();
        if (recipe == null || profiles == null || profiles.isEmpty()) return notes;
        SodiumAndOilReport so = spotSodiumAndHiddenOil(recipe);
        String blob = safeLower(recipe.getIngredients()) + " " + safeLower(recipe.getInstructions());
        boolean spicy = containsAny(blob, Arrays.asList("chili", "chilli", "mirch", "cayenne", "peppercorn"));

        for (MemberProfile p : profiles) {
            List<String> tweaks = new ArrayList<>();
            if (p.mildSpice && spicy) {
                tweaks.add("scoop portion before chili/tadka");
            }
            if (p.lowSodium && (!so.sodiumBoosters.isEmpty() || parseDouble(recipe.getSodium()) > 500)) {
                tweaks.add("skip finishing salt/achar");
            }
            if (p.highProtein && parseDouble(recipe.getProtein()) < 18) {
                tweaks.add("add extra curd, paneer, or boiled egg on side");
            }
            if (p.diabeticFriendly && "High GL".equals(estimateSatietyAndGlycemicLoad(recipe).glycemicLoadBadge)) {
                tweaks.add("pair with extra salad or swap grain for millet");
            }
            if (!tweaks.isEmpty()) {
                notes.add(p.name + ": " + joinComma(tweaks) + ".");
            }
        }
        return notes;
    }

    // ------------------------------------------------------------------
    // #22 Meal Based Hydration and Fiber Pacing Cue
    // ------------------------------------------------------------------

    public static final class HydrationCue {
        public final int targetGlasses;
        public final int loggedGlasses;
        public final int remainingGlasses;
        public final String pacingMessage;

        public HydrationCue(
                int targetGlasses,
                int loggedGlasses,
                @NonNull String pacingMessage) {
            this.targetGlasses = targetGlasses;
            this.loggedGlasses = loggedGlasses;
            this.remainingGlasses = Math.max(0, targetGlasses - loggedGlasses);
            this.pacingMessage = pacingMessage;
        }
    }

    @NonNull
    public static HydrationCue estimateHydrationAndFiberCue(
            @Nullable List<MealPlanEntity> todayPlans,
            @Nullable Map<Integer, RecipeEntity> byId,
            boolean summerHeat,
            int manualLoggedGlasses) {
        double totalSodiumMg = 0;
        double totalFiberG = 0;
        if (todayPlans != null && byId != null) {
            Set<Integer> seen = new HashSet<>();
            for (MealPlanEntity mp : todayPlans) {
                if (mp == null || !seen.add(mp.getRecipeId())) continue;
                RecipeEntity r = byId.get(mp.getRecipeId());
                if (r == null) continue;
                totalSodiumMg += parseDouble(r.getSodium());
                totalFiberG += parseDouble(r.getFiber());
            }
        }
        int target = 8;
        if (summerHeat) target += 2;
        if (totalSodiumMg >= 1800) target += 1;
        if (totalFiberG >= 28) target += 1;

        int logged = Math.max(0, manualLoggedGlasses);
        int left = Math.max(0, target - logged);
        String msg = left == 0
                ? String.format(Locale.ROOT, "Hydration target met (%d/%d glasses).", logged, target)
                : String.format(Locale.ROOT,
                "Aim for %d more glass(es) today (%d/%d target%s).",
                left, logged, target, summerHeat ? ", summer adjusted" : "");
        return new HydrationCue(target, logged, msg);
    }

    private static double parseDouble(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0.0;
        StringBuilder buf = new StringBuilder();
        boolean seenDot = false;
        boolean started = false;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (Character.isDigit(ch)) {
                buf.append(ch);
                started = true;
            } else if (ch == '.' && started && !seenDot) {
                buf.append(ch);
                seenDot = true;
            } else if (started) {
                break;
            }
        }
        if (buf.length() == 0) return 0.0;
        try {
            return Double.parseDouble(buf.toString());
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private static int valueOrZero(Map<String, Integer> map, String key) {
        Integer v = map.get(key);
        return v == null ? 0 : v;
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static String joinComma(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(list.get(i));
        }
        return sb.toString();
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
