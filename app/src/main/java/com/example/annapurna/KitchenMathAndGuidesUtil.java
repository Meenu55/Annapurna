// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Offline culinary calculators and quick reference charts: dough hydration
 * baker's percentages, air fryer to oven conversions, whistle to Instant Pot
 * and open pot timing guides, chai and filter coffee brew ratios, egg boiling
 * firmness presets, and rice/grain to water ratios.
 */
public final class KitchenMathAndGuidesUtil {

    public static final List<String> EGG_TIMING_PRESETS = Collections.unmodifiableList(Arrays.asList(
            "Soft jammy yolk: 6 mins (ice bath 2 mins)",
            "Custardy medium yolk: 8 mins (ice bath 2 mins)",
            "Firm salad yolk: 10 mins (ice bath 3 mins)",
            "Straight from fridge: add 1 minute to the times above."
    ));

    public static final List<String> GRAIN_WATER_RATIOS = Collections.unmodifiableList(Arrays.asList(
            "Basmati rice (soaked 20m): 1 : 1.5 (pot) | 1 : 1.25 (pressure cooker, 1 whistle)",
            "Sona Masoori rice: 1 : 2 (pot) | 1 : 2 (pressure cooker, 2 whistles)",
            "Brown rice: 1 : 2.5 (pot, 40m) | 1 : 2 (pressure cooker, 4 whistles)",
            "Quinoa: 1 : 2 (simmer covered 15m, rest 5m)",
            "Rolled oats: 1 : 2 (stovetop 5m) or 1 : 1 (overnight)",
            "Thick poha: rinse gently, drain, rest 5m (no boiling water)"
    ));

    public static final class DoughHydrationResult {
        public final double hydrationPercent;
        public final double saltPercent;
        public final double starterPercent;

        public DoughHydrationResult(double hydrationPercent, double saltPercent, double starterPercent) {
            this.hydrationPercent = hydrationPercent;
            this.saltPercent = saltPercent;
            this.starterPercent = starterPercent;
        }

        public String summaryText() {
            return String.format(Locale.ROOT,
                    "Hydration: %.1f%% | Salt: %.1f%% | Starter: %.1f%%",
                    hydrationPercent, saltPercent, starterPercent);
        }
    }

    public static final class OvenAirFryerResult {
        public final int tempC;
        public final int minutes;

        public OvenAirFryerResult(int tempC, int minutes) {
            this.tempC = tempC;
            this.minutes = minutes;
        }
    }

    public static final class BrewRatioResult {
        public final int cups;
        public final int waterMl;
        public final int milkMl;
        public final double teaOrCoffeeTsp;
        public final double sugarTsp;

        public BrewRatioResult(int cups, int waterMl, int milkMl,
                               double teaOrCoffeeTsp, double sugarTsp) {
            this.cups = cups;
            this.waterMl = waterMl;
            this.milkMl = milkMl;
            this.teaOrCoffeeTsp = teaOrCoffeeTsp;
            this.sugarTsp = sugarTsp;
        }
    }

    private KitchenMathAndGuidesUtil() {
    }

    /** Computes baker's percentages relative to flour weight (grams). */
    public static DoughHydrationResult calculateDoughHydration(
            double flourGrams, double waterGrams, double saltGrams, double starterGrams) {
        if (flourGrams <= 0.0) return new DoughHydrationResult(0.0, 0.0, 0.0);
        double halfStarter = Math.max(0.0, starterGrams) * 0.5;
        double totalFlour = flourGrams + halfStarter;
        double totalWater = Math.max(0.0, waterGrams) + halfStarter;
        return new DoughHydrationResult(
                (totalWater / totalFlour) * 100.0,
                (Math.max(0.0, saltGrams) / totalFlour) * 100.0,
                (Math.max(0.0, starterGrams) / flourGrams) * 100.0);
    }

    /** Converts conventional oven settings to air fryer (-15 C, roughly 20 percent faster). */
    public static OvenAirFryerResult convertOvenToAirFryer(int ovenTempC, int ovenMinutes) {
        int afTemp = Math.max(80, ovenTempC - 15);
        int afMins = Math.max(1, (int) Math.round(Math.max(1, ovenMinutes) * 0.8));
        return new OvenAirFryerResult(afTemp, afMins);
    }

    /** Converts air fryer settings back to conventional oven (+15 C, roughly 25 percent longer). */
    public static OvenAirFryerResult convertAirFryerToOven(int airFryerTempC, int airFryerMinutes) {
        int ovenTemp = Math.min(260, airFryerTempC + 15);
        int ovenMins = Math.max(1, (int) Math.round(Math.max(1, airFryerMinutes) * 1.25));
        return new OvenAirFryerResult(ovenTemp, ovenMins);
    }

    /** Maps stovetop pressure cooker whistle counts to rough Instant Pot and open pot times. */
    public static String adaptWhistlesToElectricAndPot(int whistles) {
        int safe = Math.max(1, whistles);
        int ipMins = safe * 3 + 2;
        int potMins = safe * 12;
        return String.format(Locale.ROOT,
                "%d whistles -> Instant Pot High Pressure: ~%d mins (natural release) | Open pot simmer: ~%d mins",
                safe, ipMins, potMins);
    }

    public static BrewRatioResult calculateChaiRatio(int cups) {
        int c = Math.max(1, cups);
        return new BrewRatioResult(c, c * 90, c * 90, c * 1.0, c * 1.0);
    }

    public static BrewRatioResult calculateFilterCoffeeRatio(int cups) {
        int c = Math.max(1, cups);
        return new BrewRatioResult(c, c * 40, c * 110, c * 2.0, c * 1.0);
    }
}
