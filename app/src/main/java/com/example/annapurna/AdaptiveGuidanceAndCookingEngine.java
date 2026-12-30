// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Offline adaptive cooking guidance engine covering single recipe parallel step
 * scheduling, environment adjustments (elevation and humidity), live doneness cues,
 * heat zone and induction wattage coaching, cooked leftover safety and reheating
 * advice, cookware preheat estimates, and Cooking Mode chapter jump indexing.
 */
public final class AdaptiveGuidanceAndCookingEngine {

    private static final List<String> PASSIVE_VERBS = Arrays.asList(
            "soak", "marinate", "rest", "chill", "freeze", "ferment", "rise", "proof",
            "simmer", "boil", "bake", "roast", "steam", "pressure cook", "whistle",
            "steep", "cool", "drain", "thaw"
    );

    private AdaptiveGuidanceAndCookingEngine() {
    }

    public static final class ScheduledStep {
        public final int stepNumber;
        public final String summary;
        public final boolean passive;
        public final int startMinute;
        public final int durationMinutes;
        public final String laneLabel;

        public ScheduledStep(
                int stepNumber,
                @NonNull String summary,
                boolean passive,
                int startMinute,
                int durationMinutes,
                @NonNull String laneLabel) {
            this.stepNumber = stepNumber;
            this.summary = summary;
            this.passive = passive;
            this.startMinute = startMinute;
            this.durationMinutes = durationMinutes;
            this.laneLabel = laneLabel;
        }
    }

    public static final class ParallelSchedule {
        public final List<ScheduledStep> entries;
        public final int serialMinutes;
        public final int parallelMinutes;
        public final int minutesSaved;

        public ParallelSchedule(
                @NonNull List<ScheduledStep> entries,
                int serialMinutes,
                int parallelMinutes) {
            this.entries = entries;
            this.serialMinutes = serialMinutes;
            this.parallelMinutes = parallelMinutes;
            this.minutesSaved = Math.max(0, serialMinutes - parallelMinutes);
        }
    }

    /**
     * Builds an interleaved single recipe schedule pairing passive waits with active prep steps.
     */
    @NonNull
    public static ParallelSchedule buildSingleRecipeParallelSchedule(@Nullable RecipeEntity recipe) {
        if (recipe == null) {
            return new ParallelSchedule(Collections.emptyList(), 0, 0);
        }
        List<String> steps = RecipeScalerUtil.parseInstructionSteps(
                recipe.getInstructions(), recipe.getCookingNotes());
        if (steps.isEmpty()) {
            return new ParallelSchedule(Collections.emptyList(), 0, 0);
        }

        List<ScheduledStep> out = new ArrayList<>();
        int serialTotal = 0;
        int activeClock = 0;
        int passiveEnd = 0;
        int parallelMax = 0;

        for (int i = 0; i < steps.size(); i++) {
            String raw = steps.get(i).trim();
            int detected = CookingTimerController.extractStepDurationMinutes(raw);
            String lower = raw.toLowerCase(Locale.ROOT);
            boolean isPassive = detected >= 5 && containsAny(lower, PASSIVE_VERBS);
            int duration = detected > 0 ? Math.min(detected, 240) : 4;
            serialTotal += duration;

            int startAt;
            String lane;
            boolean isTruePrep = containsAny(lower, Arrays.asList(
                    "chop", "dice", "slice", "mince", "peel", "grate", "whisk", "measure", "rinse", "prep"));
            if (isPassive) {
                startAt = Math.max(activeClock, passiveEnd);
                passiveEnd = startAt + duration;
                lane = "Passive (hands free)";
            } else {
                // Only overlap independent prep steps while a passive soak/simmer/bake waits.
                if (isTruePrep && passiveEnd > activeClock + 1) {
                    startAt = activeClock;
                    lane = "Active (overlap during wait)";
                } else {
                    startAt = Math.max(activeClock, passiveEnd);
                    lane = "Active";
                }
                activeClock = startAt + duration;
            }
            parallelMax = Math.max(parallelMax, startAt + duration);
            String stripped = stripLeadingStepNumber(raw);
            String shortSummary = stripped.length() > 70 ? stripped.substring(0, 67).trim() + "…" : stripped;
            out.add(new ScheduledStep(i + 1, shortSummary, isPassive, startAt, duration, lane));
        }

        return new ParallelSchedule(out, serialTotal, parallelMax);
    }

    private static String stripLeadingStepNumber(String raw) {
        int i = 0;
        while (i < raw.length() && Character.isDigit(raw.charAt(i))) {
            i++;
        }
        if (i > 0 && i < raw.length() && (raw.charAt(i) == '.' || raw.charAt(i) == ')')) {
            return raw.substring(i + 1).trim();
        }
        return raw;
    }

    public static final class EnvironmentAdjustment {
        public final int adjustedCookMinutes;
        public final int adjustedOvenTempC;
        public final int waterAdjustmentPercent;
        public final String fermentationWindow;
        public final List<String> notes;

        public EnvironmentAdjustment(
                int adjustedCookMinutes,
                int adjustedOvenTempC,
                int waterAdjustmentPercent,
                @NonNull String fermentationWindow,
                @NonNull List<String> notes) {
            this.adjustedCookMinutes = adjustedCookMinutes;
            this.adjustedOvenTempC = adjustedOvenTempC;
            this.waterAdjustmentPercent = waterAdjustmentPercent;
            this.fermentationWindow = fermentationWindow;
            this.notes = notes;
        }
    }

    /**
     * Adjusts recipe cook time, oven temperature, liquid ratio, and fermentation window
     * for elevation and weather humidity, building on {@link CookingCraftAndPantryUtil}.
     */
    @NonNull
    public static EnvironmentAdjustment adjustRecipeForEnvironment(
            @Nullable RecipeEntity recipe, int elevationMeters, boolean humidWeather) {
        int baseCook = recipe != null ? Math.max(0, recipe.getCookTimeMinutes()) : 0;
        String text = recipe != null
                ? safe(recipe.getInstructions()) + " " + safe(recipe.getIngredients())
                : "";
        int baseTempC = AdaptiveCookingIntelligenceUtil.extractOvenTempC(text.toLowerCase(Locale.ROOT));

        int safeElev = Math.max(0, elevationMeters);
        double timeFactor = 1.0;
        int waterPct = 0;
        int tempC = baseTempC;

        if (safeElev >= 1000) {
            int steps = safeElev / 500;
            timeFactor += Math.min(0.45, steps * 0.08);
            waterPct += Math.min(20, steps * 4);
            if (baseTempC > 0) {
                tempC = Math.min(260, baseTempC + 10);
            }
        }
        if (humidWeather) {
            waterPct -= 5;
        } else {
            waterPct += 5;
        }

        int adjCook = baseCook > 0 ? Math.max(1, (int) Math.round(baseCook * timeFactor)) : 0;
        String ferm = KitchenProblemSolversUtil.getFermentationTimingHours(
                "idli batter", humidWeather ? "summer" : "winter");

        List<String> notes = new ArrayList<>(
                CookingCraftAndPantryUtil.getAltitudeHumidityHints(safeElev, humidWeather));
        if (adjCook > 0 && adjCook != baseCook) {
            notes.add(String.format(Locale.ROOT,
                    "Adjusted active cook time: %d min (from %d min).", adjCook, baseCook));
        }
        if (tempC > 0 && tempC != baseTempC) {
            notes.add(String.format(Locale.ROOT,
                    "Adjusted baking temperature: %d C (from %d C).", tempC, baseTempC));
        }
        if (waterPct != 0) {
            notes.add(String.format(Locale.ROOT,
                    "Liquid tweak: %+d%% water or stock.", waterPct));
        }
        return new EnvironmentAdjustment(adjCook, tempC, waterPct, ferm, notes);
    }

    public static final class DonenessCue {
        public final String keyword;
        public final String cueTitle;
        public final String visualTest;

        public DonenessCue(@NonNull String keyword, @NonNull String cueTitle, @NonNull String visualTest) {
            this.keyword = keyword;
            this.cueTitle = cueTitle;
            this.visualTest = visualTest;
        }
    }

    /**
     * Detects live visual and texture doneness cues matching verbs in the active cooking step,
     * including sugar syrup stages from {@link CookingCraftAndPantryUtil#SUGAR_STAGES}.
     */
    @NonNull
    public static List<DonenessCue> detectDonenessCues(@Nullable String stepText) {
        List<DonenessCue> cues = new ArrayList<>();
        String lower = safe(stepText).toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) return cues;

        if (lower.contains("onion") && (lower.contains("saute") || lower.contains("golden") || lower.contains("caramel") || lower.contains("brown"))) {
            cues.add(new DonenessCue("onion", "Golden onions",
                    "Edges curl translucent to amber, sweet aroma, zero sharp raw smell."));
        }
        if (lower.contains("tadka") || lower.contains("temper") || lower.contains("cumin") || lower.contains("mustard seed")) {
            cues.add(new DonenessCue("tadka", "Bloomed tadka",
                    "Seeds pop briskly for 5 to 8 seconds and release a nutty aroma without darkening black."));
        }
        if (lower.contains("besan") || lower.contains("gram flour") || lower.contains("suji") || lower.contains("rava")) {
            cues.add(new DonenessCue("besan", "Roasted flour",
                    "Turns one shade warmer gold with a toasted aroma and leaves the pan slightly drier."));
        }
        if (lower.contains("syrup") || lower.contains("chashni") || lower.contains("jaggery") || lower.contains("string")) {
            cues.add(new DonenessCue("chashni", "Sugar syrup stage",
                    CookingCraftAndPantryUtil.SUGAR_STAGES.get(1) + "; "
                            + CookingCraftAndPantryUtil.SUGAR_STAGES.get(2)));
        }
        if (lower.contains("pasta") || lower.contains("noodle") || lower.contains("al dente")) {
            cues.add(new DonenessCue("al dente", "Al dente bite",
                    "Tender outside with a thin firm pinpoint at the center when snapped in half."));
        }
        if (lower.contains("batter") || lower.contains("cake") || lower.contains("ribbon")) {
            cues.add(new DonenessCue("ribbon", "Ribbon or toothpick test",
                    "Batter folds briefly like a ribbon; baked cake springs back and toothpick exits clean."));
        }
        if (lower.contains("dough") || lower.contains("knead")) {
            cues.add(new DonenessCue("dough", "Soft supple dough",
                    "Press with a fingertip: dough dimples softly and bounces partway back without sticking."));
        }
        if (lower.contains("rice") && (lower.contains("steam") || lower.contains("boil") || lower.contains("fluff") || lower.contains("cook"))) {
            cues.add(new DonenessCue("rice", "Fluffy grain check",
                    "One grain mashes cleanly with no chalky white core; rest covered 5 minutes before fluffing."));
        }
        if (lower.contains("paneer") && (lower.contains("sear") || lower.contains("fry") || lower.contains("brown"))) {
            cues.add(new DonenessCue("paneer", "Golden paneer",
                    "Light honey gold crust on two sides; pull off heat promptly so cubes stay pillowy soft."));
        }
        if (lower.contains("tomato") && (lower.contains("oil") || lower.contains("masala") || lower.contains("bhun"))) {
            cues.add(new DonenessCue("masala", "Oil separates",
                    "Tiny glistening oil droplets appear along pan edges and masala moves as one glossy paste."));
        }
        if (lower.contains("chicken") || lower.contains("fish")) {
            cues.add(new DonenessCue("protein", "Safe protein check",
                    "Fish flakes easily opaque; chicken runs clear at the thickest piece (74 C internal)."));
        }
        return cues;
    }

    public static final class HeatZoneAdvice {
        public final String flameLevel;
        public final String inductionWattage;
        public final String reason;

        public HeatZoneAdvice(
                @NonNull String flameLevel,
                @NonNull String inductionWattage,
                @NonNull String reason) {
            this.flameLevel = flameLevel;
            this.inductionWattage = inductionWattage;
            this.reason = reason;
        }

        @NonNull
        public String shortBadge() {
            return flameLevel + " (" + inductionWattage + ")";
        }
    }

    /**
     * Recommends LPG flame level and approximate induction wattage for one cooking step.
     */
    @NonNull
    public static HeatZoneAdvice suggestHeatZone(@Nullable String stepText) {
        String lower = safe(stepText).toLowerCase(Locale.ROOT);
        if (lower.contains("dum") || lower.contains("simmer") || lower.contains("slow")
                || lower.contains("reduce") || lower.contains("melt") || lower.contains("steep")
                || lower.contains("low heat") || lower.contains("low flame") || lower.contains("keep warm")) {
            return new HeatZoneAdvice("Low", "300 to 500 W",
                    "Gentle steady heat prevents scorching and lets flavors meld.");
        }
        if (lower.contains("roast") && (lower.contains("besan") || lower.contains("spice")
                || lower.contains("cashew") || lower.contains("nut") || lower.contains("garlic")
                || lower.contains("hing"))) {
            return new HeatZoneAdvice("Low", "400 to 600 W",
                    "Delicate spices and nuts burn rapidly above gentle heat.");
        }
        if (lower.contains("boil") || lower.contains("deep fry") || lower.contains("sear")
                || lower.contains("char") || lower.contains("rolling") || lower.contains("stir fry")) {
            return new HeatZoneAdvice("High", "1400 to 1800 W",
                    "Strong heat drives rapid evaporation, crisp edges, or rolling boil.");
        }
        if (lower.contains("tadka") || lower.contains("temper") || lower.contains("saute")
                || lower.contains("brown") || lower.contains("shallow fry") || lower.contains("pressure cook")) {
            return new HeatZoneAdvice("Medium", "800 to 1100 W",
                    "Balanced heat blooms aromatics evenly without smoking the oil.");
        }
        if (lower.contains("mix") || lower.contains("knead") || lower.contains("chop")
                || lower.contains("soak") || lower.contains("rinse") || lower.contains("garnish")
                || lower.contains("serve") || lower.contains("cool")) {
            return new HeatZoneAdvice("Off", "0 W",
                    "Prep, resting, or finishing step requires no active burner heat.");
        }
        return new HeatZoneAdvice("Medium Low", "600 to 900 W",
                "Default safe cooking heat for controlled evaporation and color.");
    }

    public static final class LeftoverSafetyAdvice {
        public final String coolingWindow;
        public final int fridgeDays;
        public final int freezerDays;
        public final String reheatMethod;
        public final String textureTip;

        public LeftoverSafetyAdvice(
                @NonNull String coolingWindow,
                int fridgeDays,
                int freezerDays,
                @NonNull String reheatMethod,
                @NonNull String textureTip) {
            this.coolingWindow = coolingWindow;
            this.fridgeDays = fridgeDays;
            this.freezerDays = freezerDays;
            this.reheatMethod = reheatMethod;
            this.textureTip = textureTip;
        }
    }

    /**
     * Gives dish specific safe cooling windows, storage duration, and ideal reheating method.
     */
    @NonNull
    public static LeftoverSafetyAdvice adviseLeftoverCoolingAndReheating(@Nullable RecipeEntity recipe) {
        String text = recipe != null
                ? (safe(recipe.getName()) + " " + safe(recipe.getCategory()) + " " + safe(recipe.getIngredients())).toLowerCase(Locale.ROOT)
                : "";
        if (text.contains("rice") || text.contains("biryani") || text.contains("pulao") || text.contains("khichdi")) {
            return new LeftoverSafetyAdvice(
                    "Cool shallow and refrigerate within 1 hour",
                    2, 30,
                    "Covered pan with 1 tbsp water splash or covered microwave on medium",
                    "Steam restores fluffy grains; reheat until piping hot once only.");
        }
        if (text.contains("fish") || text.contains("prawn") || text.contains("seafood")) {
            return new LeftoverSafetyAdvice(
                    "Refrigerate within 60 minutes (never leave warm)",
                    2, 30,
                    "Gentle covered skillet on low heat for 3 to 4 minutes",
                    "Avoid boiling fish curry on high or fillets flake apart and turn dry.");
        }
        if (text.contains("chicken") || text.contains("mutton") || text.contains("egg")) {
            return new LeftoverSafetyAdvice(
                    "Refrigerate within 2 hours in airtight container",
                    3, 60,
                    "Simmer gently on stove until steaming throughout (74 C)",
                    "Add a spoon of warm water or stock so gravy stays glossy.");
        }
        if (text.contains("roti") || text.contains("paratha") || text.contains("dosa") || text.contains("naan")) {
            return new LeftoverSafetyAdvice(
                    "Cool uncovered 10 minutes so steam escapes, then wrap",
                    2, 30,
                    "Hot dry cast iron tawa 20 to 30 seconds per side",
                    "Avoid microwaving rotis bare or they turn chewy within a minute.");
        }
        if (text.contains("milk") || text.contains("kheer") || text.contains("rabri") || text.contains("sweet") || text.contains("ladoo")) {
            return new LeftoverSafetyAdvice(
                    "Refrigerate dairy sweets within 2 hours",
                    3, 14,
                    "Warm milk desserts slowly on low; serve dry sweets at room temp",
                    "Stir in a splash of warm milk if kheer thickens overnight.");
        }
        return new LeftoverSafetyAdvice(
                "Cool to warm and refrigerate within 2 hours",
                3, 45,
                "Covered saucepan on medium low heat, stirring halfway",
                "Finish with fresh coriander or a squeeze of lime after reheating.");
    }

    public static final class PreheatEstimate {
        public final String cookware;
        public final String secondsRange;
        public final String readinessCue;
        public final String oilGuard;

        public PreheatEstimate(
                @NonNull String cookware,
                @NonNull String secondsRange,
                @NonNull String readinessCue,
                @NonNull String oilGuard) {
            this.cookware = cookware;
            this.secondsRange = secondsRange;
            this.readinessCue = readinessCue;
            this.oilGuard = oilGuard;
        }
    }

    /**
     * Estimates preheat time and oil smoking guard by cookware material and oil type.
     */
    @NonNull
    public static PreheatEstimate estimateCookwarePreheat(@Nullable String cookwareType, @Nullable String oilType) {
        String c = safe(cookwareType).toLowerCase(Locale.ROOT);
        String o = safe(oilType).toLowerCase(Locale.ROOT);

        String oilGuard;
        if (o.contains("butter") || o.contains("olive")) {
            oilGuard = "Moderate smoke point oil: lower flame before adding garlic or spices.";
        } else if (o.contains("mustard")) {
            oilGuard = "Heat mustard oil until faint wisp appears, then cool 15 seconds before tempering.";
        } else if (o.contains("ghee") || o.contains("peanut") || o.contains("avocado")) {
            oilGuard = "High smoke point fat: great for hot tadka and searing without acrid smoke.";
        } else {
            oilGuard = "Add oil once the pan is warm, wait for gentle shimmer, then add whole spices.";
        }

        if (c.contains("cast iron") || c.contains("iron") || c.contains("tawa")) {
            return new PreheatEstimate("Cast Iron", "150 to 210 sec (medium)",
                    "Water droplets skitter and evaporate cleanly; steady even heat retention.", oilGuard);
        }
        if (c.contains("clay") || c.contains("handi") || c.contains("earthen")) {
            return new PreheatEstimate("Clay Handi", "240 to 300 sec (low)",
                    "Always start on low flame to prevent thermal shock cracking.", oilGuard);
        }
        if (c.contains("nonstick") || c.contains("non stick") || c.contains("teflon")) {
            return new PreheatEstimate("Nonstick Pan", "45 to 75 sec (low to medium)",
                    "Never preheat empty on high flame; add oil or ingredients early.", oilGuard);
        }
        return new PreheatEstimate("Stainless Steel", "90 to 135 sec (medium)",
                    "Leidenfrost cue: one tiny water drop rolls like a pearl before adding oil.", oilGuard);
    }

    public static final class CookingChapter {
        public final int stepIndex;
        public final String label;
        public final String timestampText;

        public CookingChapter(int stepIndex, @NonNull String label, @NonNull String timestampText) {
            this.stepIndex = stepIndex;
            this.label = label;
            this.timestampText = timestampText;
        }
    }

    /**
     * Maps recipe steps and embedded timestamp prefixes into tappable Cooking Mode chapters.
     */
    @NonNull
    public static List<CookingChapter> buildCookingModeChapters(
            @Nullable RecipeEntity recipe, @Nullable List<String> steps) {
        List<CookingChapter> chapters = new ArrayList<>();
        if (steps == null || steps.isEmpty()) return chapters;

        // First pick explicit timestamped steps when present.
        for (int i = 0; i < steps.size(); i++) {
            String step = safe(steps.get(i)).trim();
            int bracket = step.indexOf('[');
            int close = bracket >= 0 ? step.indexOf(']', bracket) : -1;
            if (bracket >= 0 && close > bracket + 2 && close - bracket <= 9) {
                String maybeTime = step.substring(bracket + 1, close).trim();
                if (looksLikeClock(maybeTime)) {
                    String title = shortenChapter(step.replace(step.substring(bracket, close + 1), ""));
                    chapters.add(new CookingChapter(i, title, maybeTime));
                }
            }
        }
        if (!chapters.isEmpty()) return chapters;

        // Otherwise auto group cooking phases across the steps cleanly.
        String[] seenPhases = new String[5];
        int count = 0;
        for (int i = 0; i < steps.size(); i++) {
            String lower = safe(steps.get(i)).toLowerCase(Locale.ROOT);
            String phase = null;
            if (containsAny(lower, Arrays.asList("wash", "rinse", "soak", "chop", "dice", "slice", "knead", "peel"))) {
                phase = "Prep";
            } else if (containsAny(lower, Arrays.asList("marinate", "coat", "rub", "rest"))) {
                phase = "Marinate & Rest";
            } else if (containsAny(lower, Arrays.asList("tadka", "temper", "heat oil", "heat ghee", "mustard", "cumin"))) {
                phase = "Tadka & Aromatics";
            } else if (containsAny(lower, Arrays.asList("simmer", "boil", "bake", "pressure", "steam", "fry", "roast"))) {
                phase = "Cook & Simmer";
            } else if (containsAny(lower, Arrays.asList("garnish", "serve", "plate", "coriander", "lime"))) {
                phase = "Finish & Serve";
            }
            if (phase != null && count < seenPhases.length && !arrayContains(seenPhases, count, phase)) {
                seenPhases[count++] = phase;
                String hint = (recipe != null && i == 0 && recipe.getIntroSkipSeconds() > 0)
                        ? formatSeconds(recipe.getIntroSkipSeconds()) : ("Step " + (i + 1));
                chapters.add(new CookingChapter(i, phase, hint));
            }
        }
        return chapters;
    }

    private static boolean looksLikeClock(String s) {
        int colon = s.indexOf(':');
        if (colon <= 0 || colon >= s.length() - 1) return false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch != ':' && !Character.isDigit(ch)) return false;
        }
        return true;
    }

    private static String shortenChapter(String raw) {
        String clean = raw.trim();
        while (clean.startsWith("-") || clean.startsWith(":")) {
            clean = clean.substring(1).trim();
        }
        if (clean.length() > 26) {
            return clean.substring(0, 23).trim() + "\u2026";
        }
        return clean.isEmpty() ? "Section" : clean;
    }

    private static String formatSeconds(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        return String.format(Locale.ROOT, "%d:%02d", m, s);
    }

    private static boolean arrayContains(String[] arr, int len, String value) {
        for (int i = 0; i < len; i++) {
            if (value.equals(arr[i])) return true;
        }
        return false;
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
}
