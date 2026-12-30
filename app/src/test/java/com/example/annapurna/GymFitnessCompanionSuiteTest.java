// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class GymFitnessCompanionSuiteTest {

    private static RecipeEntity makeRecipe(
            int id, String name, String category, String ingredients,
            String cal, String prot, String carbs, String fats, String fiber, String sugar, String weightG) {
        RecipeEntity r = new RecipeEntity(name, "Home", category, "");
        r.setId(id);
        r.setIngredients(ingredients);
        r.setServings(2);
        r.setCalories(cal);
        r.setProtein(prot);
        r.setCarbs(carbs);
        r.setFats(fats);
        r.setFiber(fiber);
        r.setSugar(sugar);
        r.setServingWeightGrams(weightG);
        return r;
    }

    @Test
    public void testProteinEfficiencyAndCost() {
        RecipeEntity lean = makeRecipe(1, "Chicken Tikka", "Non Veg", "200 g chicken breast",
                "220", "32", "4", "7", "1", "1", "200");
        RecipeEntity heavy = makeRecipe(2, "Gulab Jamun", "Sweet", "sugar, khoya",
                "380", "5", "55", "15", "0", "35", "120");

        GymProteinAndPhaseEngine.EfficiencyScore s1 = GymProteinAndPhaseEngine.computeProteinEfficiency(lean);
        assertEquals("Elite Lean", s1.tier);
        assertTrue(s1.proteinPer100Kcal > 14.0);

        List<GymProteinAndPhaseEngine.EfficiencyScore> ranked =
                GymProteinAndPhaseEngine.rankByProteinEfficiency(Arrays.asList(heavy, lean));
        assertEquals(2, ranked.size());
        assertEquals("Chicken Tikka", ranked.get(0).recipe.getName());

        List<GymProteinAndPhaseEngine.ProteinCostEntry> costs =
                GymProteinAndPhaseEngine.getTypicalIndianProteinCosts();
        assertFalse(costs.isEmpty());
        assertTrue(costs.get(0).costPer10gProtein <= costs.get(costs.size() - 1).costPer10gProtein);
    }

    @Test
    public void testLeucineDistributionAndUpgrades() {
        RecipeEntity wheyOats = makeRecipe(1, "Whey Oats Bowl", "Breakfast", "1 scoop whey, 50 g oats, milk",
                "350", "34", "38", "6", "5", "4", "300");
        GymProteinAndPhaseEngine.LeucineEstimate leu = GymProteinAndPhaseEngine.estimateLeucineTrigger(wheyOats);
        assertTrue(leu.triggersMps);
        assertTrue(leu.estimatedGrams >= 2.5);

        GymProteinAndPhaseEngine.DistributionReport even =
                GymProteinAndPhaseEngine.auditProteinDistribution(30, 35, 25, 35);
        assertTrue(even.balanced);

        GymProteinAndPhaseEngine.DistributionReport skewed =
                GymProteinAndPhaseEngine.auditProteinDistribution(5, 20, 0, 80);
        assertFalse(skewed.balanced);

        RecipeEntity poha = makeRecipe(2, "Kanda Poha", "Breakfast", "poha, onion",
                "250", "5", "45", "5", "2", "1", "220");
        List<String> upgrades = GymProteinAndPhaseEngine.suggestProteinUpgrades(poha);
        assertFalse(upgrades.isEmpty());
        assertTrue(upgrades.get(0).toLowerCase().contains("soya"));
    }

    @Test
    public void testRawCookedBrandPresetsAndGoalPhases() {
        Context ctx = RuntimeEnvironment.getApplication();

        GymProteinAndPhaseEngine.ScaledWeightResult rawRice =
                GymProteinAndPhaseEngine.convertRawCookedWeight("Basmati Rice", 100, true);
        assertEquals(280.0, rawRice.cookedGrams, 0.5);

        GymProteinAndPhaseEngine.ScaledWeightResult cookedChicken =
                GymProteinAndPhaseEngine.convertRawCookedWeight("Chicken Breast", 150, false);
        assertEquals(200.0, cookedChicken.rawGrams, 0.5);

        GymProteinAndPhaseEngine.BrandPreset preset =
                new GymProteinAndPhaseEngine.BrandPreset("ON Gold Whey", 30.4, 120, 24, 3, 1.5);
        GymProteinAndPhaseEngine.saveBrandPreset(ctx, preset);
        List<GymProteinAndPhaseEngine.BrandPreset> loaded = GymProteinAndPhaseEngine.loadBrandPresets(ctx);
        assertEquals(1, loaded.size());
        assertEquals("ON Gold Whey", loaded.get(0).label);

        GymProteinAndPhaseEngine.saveGoalPhase(ctx, GymProteinAndPhaseEngine.GoalPhase.CUT, 75.0);
        assertEquals(GymProteinAndPhaseEngine.GoalPhase.CUT, GymProteinAndPhaseEngine.loadGoalPhase(ctx));
        assertEquals(75.0, GymProteinAndPhaseEngine.loadBodyweightTargetKg(ctx), 0.1);

        GymProteinAndPhaseEngine.PhaseTargets cut =
                GymProteinAndPhaseEngine.computePhaseTargets(GymProteinAndPhaseEngine.GoalPhase.CUT, 2200, 75.0);
        assertEquals(1800, cut.calories);
        assertEquals(150, cut.proteinG);

        String warn = GymProteinAndPhaseEngine.evaluateDeficitSafety(2500, 1100, 70.0);
        assertTrue(warn.contains("Aggressive deficit"));

        String safe = GymProteinAndPhaseEngine.evaluateDeficitSafety(2200, 1800, 75.0);
        assertTrue(safe.contains("Sustainable deficit"));
    }

    @Test
    public void testVolumeFilterRefeedBankAndRingsView() {
        Context ctx = RuntimeEnvironment.getApplication();
        RecipeEntity cucumberSalad = makeRecipe(1, "Kachumber Salad", "Side", "cucumber, tomato",
                "90", "3", "15", "2", "4", "4", "220");
        RecipeEntity halwa = makeRecipe(2, "Sooji Halwa", "Sweet", "suji, ghee, sugar",
                "420", "4", "55", "20", "1", "30", "120");
        List<RecipeEntity> filtered =
                GymProteinAndPhaseEngine.filterHighVolumeLowCalorie(Arrays.asList(cucumberSalad, halwa));
        assertEquals(1, filtered.size());
        assertEquals("Kachumber Salad", filtered.get(0).getName());

        GymProteinAndPhaseEngine.PhaseTargets refeed =
                GymProteinAndPhaseEngine.buildRefeedDayTargets(2200, 70.0);
        assertTrue(refeed.carbsG > 250);
        assertFalse(GymProteinAndPhaseEngine.getCleanBulkBoosters().isEmpty());

        GymProteinAndPhaseEngine.CalorieBankReport bank =
                GymProteinAndPhaseEngine.computeWeeklyCalorieBank(2000, Arrays.asList(1800, 1900, 2000));
        assertEquals(14000, bank.weeklyBudget);
        assertEquals(8300, bank.remainingBudget);
        assertEquals(2075, bank.suggestedPerRemainingDay);

        GymProteinAndPhaseEngine.MacroRingState state =
                GymProteinAndPhaseEngine.computeRingProgress(100, 150, 40, refeed);
        assertTrue(state.proteinPct > 0 && state.proteinPct <= 100);

        MacroTargetRingsView ringsView = new MacroTargetRingsView(ctx);
        ringsView.setRingState(state);
        ringsView.measure(
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.AT_MOST));
        ringsView.layout(0, 0, ringsView.getMeasuredWidth(), ringsView.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(
                Math.max(1, ringsView.getMeasuredWidth()),
                Math.max(1, ringsView.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        ringsView.draw(new Canvas(bmp));
        assertNotNull(ringsView.getContentDescription());
    }

    @Test
    public void testFuelingCarbCyclingAndWindows() {
        Context ctx = RuntimeEnvironment.getApplication();
        GymFuelingAndPrepEngine.saveDayTrainingTag(ctx, "Monday", GymFuelingAndPrepEngine.DayTrainingTag.LEGS);
        assertEquals(GymFuelingAndPrepEngine.DayTrainingTag.LEGS,
                GymFuelingAndPrepEngine.loadDayTrainingTag(ctx, "Monday"));

        GymProteinAndPhaseEngine.PhaseTargets base =
                new GymProteinAndPhaseEngine.PhaseTargets(GymProteinAndPhaseEngine.GoalPhase.MAINTAIN, 2200, 140, 240, 75);
        GymProteinAndPhaseEngine.PhaseTargets legDay =
                GymFuelingAndPrepEngine.adjustTargetsForTrainingDay(base, GymFuelingAndPrepEngine.DayTrainingTag.LEGS);
        GymProteinAndPhaseEngine.PhaseTargets restDay =
                GymFuelingAndPrepEngine.adjustTargetsForTrainingDay(base, GymFuelingAndPrepEngine.DayTrainingTag.REST);
        assertTrue(legDay.carbsG > restDay.carbsG);

        RecipeEntity bananaCoffee = makeRecipe(1, "Banana Coffee Shake", "Beverage", "banana, coffee, milk",
                "190", "8", "32", "3", "2", "15", "250");
        RecipeEntity chickenRice = makeRecipe(2, "Chicken Rice Curry", "Main", "chicken, rice",
                "420", "32", "45", "10", "2", "2", "300");
        RecipeEntity paneerRaita = makeRecipe(3, "Paneer Curd Bowl", "Dinner", "paneer, curd, jeera",
                "260", "20", "8", "15", "0", "3", "200");

        List<RecipeEntity> vault = Arrays.asList(bananaCoffee, chickenRice, paneerRaita);
        assertFalse(GymFuelingAndPrepEngine.findPreWorkoutMeals(vault, 30).isEmpty());
        assertEquals("Chicken Rice Curry", GymFuelingAndPrepEngine.findPostWorkoutMeals(vault).get(0).getName());
        assertFalse(GymFuelingAndPrepEngine.findPreBedProteinMeals(vault).isEmpty());

        assertTrue(GymFuelingAndPrepEngine.buildFastedTrainingGuide(70.0).contains("490 ml"));
        assertTrue(GymFuelingAndPrepEngine.buildEnduranceElectrolyteCard(120).contains("750 ml"));
    }

    @Test
    public void testBatchPrepLabelsPotSplitterBlocksOilSprayAndReheat() {
        Context ctx = RuntimeEnvironment.getApplication();
        RecipeEntity rajma = makeRecipe(1, "Rajma Rice", "Main", "1 cup rajma\n2 tbsp oil",
                "380", "16", "52", "9", "8", "2", "320");
        GymFuelingAndPrepEngine.BatchBoxPlan plan = GymFuelingAndPrepEngine.calculateBatchPrepBoxes(rajma, 4);
        assertEquals(4, plan.boxCount);
        assertTrue(plan.scaledIngredients.contains("2 cup rajma"));

        String html = GymFuelingAndPrepEngine.buildPrintableBoxLabelsHtml("Rajma Rice", plan, "2026-12-30", "2027-01-02");
        assertTrue(html.contains("Box 1/4"));
        assertTrue(html.contains("Box 4/4"));

        GymFuelingAndPrepEngine.PortionMacros pm =
                GymFuelingAndPrepEngine.splitCookedPotMacros(1600, 80, 200, 40, 1000, 250);
        assertEquals(400, pm.calories);
        assertEquals(20.0, pm.protein, 0.01);

        GymFuelingAndPrepEngine.PrepBlock soya = new GymFuelingAndPrepEngine.PrepBlock("Boiled Soya", 115, 17.5, 11, 0.2);
        GymFuelingAndPrepEngine.savePrepBlock(ctx, soya);
        List<GymFuelingAndPrepEngine.PrepBlock> blocks = GymFuelingAndPrepEngine.loadPrepBlocks(ctx);
        assertEquals(1, blocks.size());
        GymFuelingAndPrepEngine.PortionMacros bowl =
                GymFuelingAndPrepEngine.buildBowlMacros(blocks, Collections.singletonList(200.0));
        assertEquals(230, bowl.calories);
        assertEquals(35.0, bowl.protein, 0.1);

        GymFuelingAndPrepEngine.OilSprayResult spray = GymFuelingAndPrepEngine.applyOilSprayMode(rajma, 2);
        assertTrue(spray.savedKcal > 0);
        assertTrue(spray.sprayModeKcal < spray.originalKcal);

        RecipeEntity dosa = makeRecipe(2, "Masala Dosa", "Breakfast", "batter",
                "320", "6", "50", "10", "3", "2", "180");
        assertTrue(GymFuelingAndPrepEngine.isReheatFriendly(rajma));
        assertFalse(GymFuelingAndPrepEngine.isReheatFriendly(dosa));
    }

    @Test
    public void testIndianGuidesTrackingAndStaples() {
        Context ctx = RuntimeEnvironment.getApplication();

        assertEquals(6, GymIndianAndTrackingEngine.getVegProteinCombos().size());
        RecipeEntity dal = makeRecipe(1, "Moong Dal Tadka", "Main", "moong dal, ghee",
                "190", "12", "24", "5", "6", "1", "220");
        assertTrue(GymIndianAndTrackingEngine.suggestVegComboComplement(dal).toLowerCase().contains("rice"));

        assertTrue(GymIndianAndTrackingEngine.get25gProteinSwaps().size() >= 8);
        GymIndianAndTrackingEngine.PaneerYieldResult yield =
                GymIndianAndTrackingEngine.calculateHomemadePaneerYield(2.0, true);
        assertEquals(300, yield.estimatedPaneerGrams);
        assertEquals(63.0, yield.estimatedProteinGrams, 0.5);

        assertFalse(GymIndianAndTrackingEngine.getTravelAndFestivalTips().isEmpty());
        assertFalse(GymIndianAndTrackingEngine.getStreetFoodSwaps().isEmpty());

        String dateKey = "2026-12-30";
        assertFalse(GymIndianAndTrackingEngine.isSupplementDone(ctx, dateKey, "creatine"));
        GymIndianAndTrackingEngine.setSupplementDone(ctx, dateKey, "creatine", true);
        assertTrue(GymIndianAndTrackingEngine.isSupplementDone(ctx, dateKey, "creatine"));

        GymIndianAndTrackingEngine.HydrationPlan hyd =
                GymIndianAndTrackingEngine.calculateWorkoutHydration(70.0, 60, true);
        assertTrue(hyd.totalLiters > 3.2);

        GymIndianAndTrackingEngine.logBodyweight(ctx, "2026-12-28", 74.0);
        GymIndianAndTrackingEngine.logBodyweight(ctx, "2026-12-29", 73.6);
        GymIndianAndTrackingEngine.logBodyweight(ctx, "2026-12-30", 73.4);
        double avg = GymIndianAndTrackingEngine.compute7DayMovingAverage(
                GymIndianAndTrackingEngine.loadBodyweightLog(ctx));
        assertEquals(73.66, avg, 0.05);

        GymIndianAndTrackingEngine.AdaptiveTdeeResult tdee =
                GymIndianAndTrackingEngine.estimateAdaptiveTdee(2000.0, -0.5);
        assertEquals(2550, tdee.estimatedTdee);

        assertTrue(GymIndianAndTrackingEngine.getLifterGroceryStaples().size() >= 10);
    }
}
