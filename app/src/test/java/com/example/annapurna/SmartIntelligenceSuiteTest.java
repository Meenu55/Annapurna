// SPDX-License-Identifier: MIT
package com.example.annapurna;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SmartIntelligenceSuiteTest {

    @Test
    public void adaptiveCooking_bottlenecksConflictsSplitRipplesAndSpice() {
        RecipeEntity chole = new RecipeEntity("Chole", "Mom", "Main Course", "");
        chole.setId(1);
        chole.setIngredients("1 cup chickpeas\n1 tsp red chili powder\n1/2 tsp turmeric");
        chole.setInstructions("Soak chickpeas overnight before pressure cooking for 6 whistles. Bake at 180 C for 30 min.");

        List<AdaptiveCookingIntelligenceUtil.PrepBottleneck> bn =
                AdaptiveCookingIntelligenceUtil.detectPrepBottlenecks(chole);
        assertFalse(bn.isEmpty());
        assertEquals(480, bn.get(0).estimatedMinutes);

        List<String> spice = AdaptiveCookingIntelligenceUtil.suggestChiliAdjustments(
                chole.getIngredients(), 0.7);
        assertEquals(1, spice.size());
        assertTrue(spice.get(0).contains("Reduce"));

        RecipeEntity crisp = new RecipeEntity("Roasted Cauliflower", "Mom", "Side Dish", "");
        crisp.setInstructions("Roast in oven at 220 C for 25 min.");
        AdaptiveCookingIntelligenceUtil.KitchenConflictReport report =
                AdaptiveCookingIntelligenceUtil.resolveKitchenConflicts(Arrays.asList(chole, crisp), 1);
        assertTrue(report.hasOvenConflict);
        assertFalse(report.suggestions.isEmpty());

        List<String> split = AdaptiveCookingIntelligenceUtil.splitDenseStep(
                "Heat oil in a heavy pan and crackle cumin seeds. Saute onions for 6 minutes until golden brown. Stir in tomatoes and dry spices; cook until oil separates.");
        assertTrue(split.size() >= 3);

        List<String> ripples = AdaptiveCookingIntelligenceUtil.getSubstitutionRippleHints(
                "curd", "Simmer curry gently.");
        assertFalse(ripples.isEmpty());
    }

    @Test
    public void smartInputAndVision_nlCommandOcrGeometryVoiceAndDictation() {
        List<SmartInputAndVisionUtil.ParsedKitchenCommand> cmds =
                SmartInputAndVisionUtil.parseNaturalCommand(
                        "bought 2 kg onions, half dozen eggs, running low on haldi, need milk");
        assertEquals(4, cmds.size());
        assertEquals(SmartInputAndVisionUtil.ParsedKitchenCommand.ACTION_ADD_PANTRY, cmds.get(0).action);
        assertEquals("2 kg", cmds.get(0).quantityText);
        assertEquals(SmartInputAndVisionUtil.ParsedKitchenCommand.ACTION_MARK_LOW, cmds.get(2).action);
        assertEquals(SmartInputAndVisionUtil.ParsedKitchenCommand.ACTION_ADD_GROCERY, cmds.get(3).action);

        List<SmartInputAndVisionUtil.OcrBlock> blocks = Arrays.asList(
                new SmartInputAndVisionUtil.OcrBlock("Dal Tadka", 20, 10, 300, 40),
                new SmartInputAndVisionUtil.OcrBlock("Ingredients", 20, 60, 200, 90),
                new SmartInputAndVisionUtil.OcrBlock("1 cup toor dal", 20, 100, 250, 130),
                new SmartInputAndVisionUtil.OcrBlock("Method", 20, 160, 200, 190),
                new SmartInputAndVisionUtil.OcrBlock("Pressure cook 3 whistles", 20, 200, 350, 230),
                new SmartInputAndVisionUtil.OcrBlock("Tip: add hing last", 20, 250, 300, 280)
        );
        SmartInputAndVisionUtil.SegmentedRecipePage page =
                SmartInputAndVisionUtil.segmentOcrLinesByGeometry(blocks, 600);
        assertEquals("Dal Tadka", page.title);
        assertTrue(page.ingredients.contains("toor dal"));
        assertTrue(page.instructions.contains("Pressure cook"));
        assertTrue(page.marginNotes.contains("hing"));

        RecipeEntity dal = new RecipeEntity("Dal", "Mom", "Main Course", "");
        dal.setIngredients("1 tsp cumin seeds\n1 cup toor dal");
        assertEquals("NEXT", SmartInputAndVisionUtil.answerVoiceQuery("next step", dal, "Step 1", 0).action);
        assertTrue(SmartInputAndVisionUtil.answerVoiceQuery("how much cumin", dal, "Step 1", 0)
                .spokenText.contains("1 tsp cumin"));
        assertTrue(SmartInputAndVisionUtil.answerVoiceQuery("time left", dal, "Step 1", 125)
                .spokenText.contains("2 minutes"));

        SmartInputAndVisionUtil.ParsedDictatedRecipe dictated =
                SmartInputAndVisionUtil.parseDictatedRecipe(
                        "Simple Khichdi ingredients are 1 cup rice, 1 cup moong dal first step rinse dal then cook for 15 minutes serves four");
        assertEquals("Simple Khichdi", dictated.title);
        assertEquals(4, dictated.servings);
        assertEquals(15, dictated.cookMinutes);
        assertTrue(dictated.ingredients.contains("moong dal"));
    }

    @Test
    public void smartPlanning_dinnerPickerFatigueBatchPrepPerishableAndMood() {
        long now = 100L * 24 * 60 * 60 * 1000L;
        RecipeEntity r1 = new RecipeEntity("Palak Paneer", "Mom", "Main Course", "");
        r1.setId(1);
        r1.setPrepTimeMinutes(10);
        r1.setCookTimeMinutes(15);
        r1.setIngredients("250 g spinach\n200 g paneer\n1 onion");

        RecipeEntity r2 = new RecipeEntity("Paneer Bhurji", "Mom", "Main Course", "");
        r2.setId(2);
        r2.setPrepTimeMinutes(10);
        r2.setCookTimeMinutes(12);
        r2.setIngredients("200 g paneer\n1 onion\n1 tomato");

        RecipeEntity r3 = new RecipeEntity("Masala Chai", "Mom", "Beverages", "");
        r3.setId(3);
        r3.setPrepTimeMinutes(5);
        r3.setCookTimeMinutes(10);

        PantryItemEntity p1 = new PantryItemEntity("Cottage cheese", "200 g");
        List<SmartPlanningEngineUtil.DinnerPick> picks =
                SmartPlanningEngineUtil.pickCookTonight(Arrays.asList(r1, r2, r3),
                        Collections.singletonList(p1), now, 3);
        assertEquals(2, picks.size()); // Beverage excluded

        Map<Integer, RecipeEntity> map = new HashMap<>();
        map.put(1, r1);
        map.put(2, r2);
        List<MealPlanEntity> plans = Arrays.asList(
                new MealPlanEntity("Monday", "Dinner", 1, "Palak Paneer"),
                new MealPlanEntity("Tuesday", "Dinner", 2, "Paneer Bhurji")
        );
        List<SmartPlanningEngineUtil.FatigueWarning> fatigue =
                SmartPlanningEngineUtil.detectPlanFatigue(plans, map);
        assertFalse(fatigue.isEmpty());
        assertEquals("paneer", fatigue.get(0).ingredient);

        List<SmartPlanningEngineUtil.SharedPrepItem> shared =
                SmartPlanningEngineUtil.findSharedBatchPrep(plans, map);
        assertFalse(shared.isEmpty());
        assertEquals("onion", shared.get(0).ingredient);

        List<RecipeEntity> chain =
                SmartPlanningEngineUtil.buildPerishableFinishChain("kothimbir", Arrays.asList(r1, r2));
        assertTrue(chain.isEmpty());
        List<RecipeEntity> spinachChain =
                SmartPlanningEngineUtil.buildPerishableFinishChain("spinach", Arrays.asList(r1, r2));
        assertEquals(1, spinachChain.size());

        List<RecipeEntity> rainy = SmartPlanningEngineUtil.rankByContextMood(Arrays.asList(r1, r3), "RAINY");
        assertEquals("Masala Chai", rainy.get(0).getName());
    }

    @Test
    public void pantryAndNutritionBrain_depletionStockoutAtwaterAliasGapsDigestAndFamilies() {
        List<SmartPantryAndNutritionBrainUtil.DepletionSuggestion> dep =
                SmartPantryAndNutritionBrainUtil.classifyDepletionItems("2 eggs\n1 pinch salt\n1/2 tsp turmeric\n200 g paneer");
        assertTrue(dep.get(0).likelyCountable);
        assertFalse(dep.get(1).likelyCountable);
        assertFalse(dep.get(2).likelyCountable);
        assertTrue(dep.get(3).likelyCountable);

        assertTrue(SmartPantryAndNutritionBrainUtil.areSameIngredient("1 bunch kothimbir", "2 tbsp cilantro"));
        assertTrue(SmartPantryAndNutritionBrainUtil.areSameIngredient("haldi powder", "manjal"));
        assertTrue(SmartPantryAndNutritionBrainUtil.areSameIngredient("chhole", "kabuli chana"));

        SmartPantryAndNutritionBrainUtil.AtwaterAudit bad =
                ExtractionAccuracyUtil.checkAtwaterConsistency(950, 10, 30, 10);
        assertFalse(bad.credible);
        assertEquals(250, bad.suggestedCalories);

        SmartPantryAndNutritionBrainUtil.AtwaterAudit good =
                ExtractionAccuracyUtil.checkAtwaterConsistency(300, 15, 30, 13);
        assertTrue(good.credible);

        List<String> gaps = SmartPantryAndNutritionBrainUtil.findMacroGapFillers(25, 60, 10, 25, 1300, 1800);
        assertTrue(gaps.size() >= 2);

        RecipeEntity d1 = new RecipeEntity("Mom's Dal Tadka", "Mom", "Main Course", "");
        d1.setId(10);
        d1.setPrepTimeMinutes(10);
        d1.setCookTimeMinutes(20);
        d1.setCookCount(3);
        d1.setIngredients("1 cup toor dal\n1 onion");

        RecipeEntity d2 = new RecipeEntity("Quick Dal Tadka", "Shashank", "Main Course", "");
        d2.setId(11);
        d2.setPrepTimeMinutes(5);
        d2.setCookTimeMinutes(15);
        d2.setIngredients("1 cup toor dal\n1 onion");

        SmartPantryAndNutritionBrainUtil.InsightsDigest digest =
                SmartPantryAndNutritionBrainUtil.buildMonthlyInsightsDigest(
                        Arrays.asList(d1, d2), System.currentTimeMillis());
        assertEquals("Main Course", digest.topCategory);
        assertFalse(digest.topRepeatedIngredients.isEmpty());

        List<SmartPantryAndNutritionBrainUtil.RecipeFamily> families =
                SmartPantryAndNutritionBrainUtil.clusterRecipeFamilies(Arrays.asList(d1, d2));
        assertEquals(1, families.size());
        assertEquals(2, families.get(0).members.size());

        Map<Integer, RecipeEntity> map = new HashMap<>();
        map.put(10, d1);
        List<SmartPantryAndNutritionBrainUtil.StockoutWarning> stockouts =
                SmartPantryAndNutritionBrainUtil.predictStockouts(
                        Collections.singletonList(new MealPlanEntity("Thursday", "Dinner", 10, "Dal Tadka")),
                        map,
                        Collections.emptyList());
        assertFalse(stockouts.isEmpty());
    }
}
