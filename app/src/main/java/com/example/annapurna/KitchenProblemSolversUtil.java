// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Offline cooking problem solvers: reverse dinner finish timelines,
 * kitchen rescue tips, baking pan and kadai size scaling, room temperature
 * fermentation timings, oil smoke point guides, and spice blend batch scalers.
 */
public final class KitchenProblemSolversUtil {

    private KitchenProblemSolversUtil() {
    }

    public static final class DishTiming {
        public final String name;
        public final int totalMinutes;

        public DishTiming(String name, int totalMinutes) {
            this.name = name == null ? "" : name.trim();
            this.totalMinutes = Math.max(0, totalMinutes);
        }
    }

    public static final class TimelineEntry {
        public final String dishName;
        public final String startTime;
        public final int minutesBeforeServe;

        public TimelineEntry(String dishName, String startTime, int minutesBeforeServe) {
            this.dishName = dishName;
            this.startTime = startTime;
            this.minutesBeforeServe = minutesBeforeServe;
        }
    }

    public static final class RescueTip {
        public final String problem;
        public final String fix;

        public RescueTip(String problem, String fix) {
            this.problem = problem;
            this.fix = fix;
        }
    }

    public enum PanShape { ROUND, SQUARE, LOAF, KADAI }

    public static final class PanSpec {
        public final PanShape shape;
        public final double widthOrDiameterInches;
        public final double lengthInches;

        public PanSpec(PanShape shape, double widthOrDiameterInches, double lengthInches) {
            this.shape = shape;
            this.widthOrDiameterInches = Math.max(1.0, widthOrDiameterInches);
            this.lengthInches = Math.max(1.0, lengthInches);
        }

        public double surfaceAreaSqIn() {
            if (shape == PanShape.ROUND || shape == PanShape.KADAI) {
                double r = widthOrDiameterInches / 2.0;
                return Math.PI * r * r;
            }
            if (shape == PanShape.SQUARE) {
                return widthOrDiameterInches * widthOrDiameterInches;
            }
            return widthOrDiameterInches * lengthInches;
        }
    }

    public static final List<RescueTip> ALL_RESCUE_TIPS = Collections.unmodifiableList(buildRescueTips());

    private static List<RescueTip> buildRescueTips() {
        List<RescueTip> list = new ArrayList<>();
        list.add(new RescueTip("Too salty", "Add a peeled raw potato quarter for 10 mins, or balance with a splash of cream, curd, or extra unsalted gravy."));
        list.add(new RescueTip("Too spicy", "Stir in ghee, butter, fresh cream, coconut milk, or a squeeze of lemon with a pinch of jaggery."));
        list.add(new RescueTip("Too sour", "Round out sharpness with a pinch of sugar or jaggery, cashew paste, or warm milk."));
        list.add(new RescueTip("Gravy too thin", "Simmer uncovered, or stir in roasted besan slurry, ground soaked cashews, or mashed boiled potato."));
        list.add(new RescueTip("Slight burnt smell", "Transfer the top layer cleanly to a fresh pot without scraping the bottom; add a hint of ghee and fresh coriander."));
        list.add(new RescueTip("Curdled yogurt gravy", "Whisk off the heat with a spoon of gram flour paste and gently warm on low flame."));
        list.add(new RescueTip("Undercooked rice", "Sprinkle 2 tbsp hot water, cover tightly with a cloth under the lid, and steam on lowest flame for 6 mins."));
        list.add(new RescueTip("Lumpy sauce", "Pass through a fine sieve or blend briefly with a hand blender until glossy."));
        return list;
    }

    public static final String OIL_SMOKE_POINTS_GUIDE =
            "Ghee: 250 C (high heat tadka, roasting)\n"
                    + "Peanut oil: 232 C (deep frying, stir fry)\n"
                    + "Mustard oil: 250 C (Indian pickles, sabzi)\n"
                    + "Coconut oil: 177 C (medium saute, Kerala dishes)\n"
                    + "Olive oil (extra virgin): 190 C (salads, light saute)\n"
                    + "Butter: 150 C (finishing, baking, low saute)\n\n"
                    + "Cookware heat cues:\n"
                    + "Cast iron: preheat slow, ideal for dosa and searing.\n"
                    + "Triply stainless: water droplet dance test before oil.\n"
                    + "Nonstick: stick to low or medium heat only.";

    /**
     * Reverse schedules dishes so everything finishes together at targetHour24:targetMin.
     */
    @NonNull
    public static List<TimelineEntry> buildDinnerFinishTimeline(
            @Nullable List<DishTiming> dishes,
            int targetHour24,
            int targetMin
    ) {
        List<TimelineEntry> out = new ArrayList<>();
        if (dishes == null || dishes.isEmpty()) {
            return out;
        }
        List<DishTiming> sorted = new ArrayList<>(dishes);
        sorted.sort((a, b) -> Integer.compare(b.totalMinutes, a.totalMinutes));
        int targetTotalMinutes = ((targetHour24 % 24 + 24) % 24) * 60 + Math.max(0, Math.min(59, targetMin));
        for (DishTiming dish : sorted) {
            int startTotal = ((targetTotalMinutes - dish.totalMinutes) % 1440 + 1440) % 1440;
            int h = startTotal / 60;
            int m = startTotal % 60;
            String formatted = String.format(Locale.US, "%02d:%02d", h, m);
            out.add(new TimelineEntry(dish.name, formatted, dish.totalMinutes));
        }
        return out;
    }

    /**
     * Searches offline kitchen rescue cards for a matching slip.
     */
    @Nullable
    public static RescueTip findKitchenRescueTip(@Nullable String problemQuery) {
        if (problemQuery == null || problemQuery.trim().isEmpty()) {
            return ALL_RESCUE_TIPS.get(0);
        }
        String q = problemQuery.trim().toLowerCase(Locale.ROOT);
        for (RescueTip tip : ALL_RESCUE_TIPS) {
            if (tip.problem.toLowerCase(Locale.ROOT).contains(q)
                    || tip.fix.toLowerCase(Locale.ROOT).contains(q)) {
                return tip;
            }
        }
        return null;
    }

    /**
     * Computes batter or gravy multiplier when moving between cake tins or kadais.
     */
    public static double convertPanScaleFactor(@NonNull PanSpec source, @NonNull PanSpec target) {
        double srcArea = source.surfaceAreaSqIn();
        if (srcArea <= 0.0) return 1.0;
        return Math.round((target.surfaceAreaSqIn() / srcArea) * 100.0) / 100.0;
    }

    /**
     * Rough room temperature fermentation hours for Indian and baking staples.
     */
    @NonNull
    public static String getFermentationTimingHours(@Nullable String item, @Nullable String roomBucket) {
        String key = item == null ? "" : item.trim().toLowerCase(Locale.ROOT);
        String room = roomBucket == null ? "moderate" : roomBucket.trim().toLowerCase(Locale.ROOT);
        boolean warm = room.contains("warm") || room.contains("summer");
        boolean cool = room.contains("cool") || room.contains("winter");
        if (key.contains("idli") || key.contains("dosa")) {
            return warm ? "6 to 8 hours" : (cool ? "12 to 16 hours" : "8 to 10 hours");
        }
        if (key.contains("curd") || key.contains("dahi")) {
            return warm ? "4 to 5 hours" : (cool ? "8 to 12 hours" : "6 to 7 hours");
        }
        if (key.contains("sourdough")) {
            return warm ? "3 to 4 hours bulk" : (cool ? "6 to 8 hours bulk" : "4 to 6 hours bulk");
        }
        return warm ? "45 to 60 mins" : (cool ? "90 to 120 mins" : "60 to 75 mins");
    }

    /**
     * Scales whole spice blend ratios to an exact jar weight in grams.
     */
    @NonNull
    public static Map<String, Double> scaleSpiceBlend(@Nullable String blendKey, double targetGrams) {
        Map<String, Double> base = new LinkedHashMap<>();
        String key = blendKey == null ? "" : blendKey.trim().toLowerCase(Locale.ROOT);
        if (key.contains("chai")) {
            base.put("Green cardamom", 35.0);
            base.put("Dry ginger powder", 25.0);
            base.put("Cinnamon", 15.0);
            base.put("Black pepper", 15.0);
            base.put("Cloves", 10.0);
        } else if (key.contains("sambhar") || key.contains("sambar")) {
            base.put("Coriander seeds", 40.0);
            base.put("Dry red chillies", 20.0);
            base.put("Chana dal", 15.0);
            base.put("Toor dal", 10.0);
            base.put("Cumin seeds", 8.0);
            base.put("Fenugreek seeds", 4.0);
            base.put("Turmeric powder", 3.0);
        } else {
            // Garam masala default ratios (sum = 100)
            base.put("Coriander seeds", 32.0);
            base.put("Cumin seeds", 22.0);
            base.put("Black pepper", 12.0);
            base.put("Green cardamom", 10.0);
            base.put("Cinnamon", 10.0);
            base.put("Cloves", 7.0);
            base.put("Black cardamom", 7.0);
        }
        double safeTarget = Math.max(10.0, targetGrams);
        Map<String, Double> scaled = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : base.entrySet()) {
            double grams = Math.round((entry.getValue() * safeTarget / 100.0) * 10.0) / 10.0;
            scaled.put(entry.getKey(), grams);
        }
        return scaled;
    }

    @NonNull
    public static String formatSpiceBlend(@Nullable String blendKey, double targetGrams) {
        Map<String, Double> map = scaleSpiceBlend(blendKey, targetGrams);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : map.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.getKey()).append(": ").append(e.getValue()).append(" g");
        }
        return sb.toString();
    }
}
