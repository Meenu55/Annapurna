// SPDX-License-Identifier: MIT
package com.example.annapurna;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SmartPairingAndSwapUtilTest {

    @Test
    public void suggestPairings_prioritizesSavedVaultRecipes() {
        RecipeEntity paratha = new RecipeEntity("Aloo Paratha", "Dadi", "Breakfast", "");
        paratha.setId(1);
        paratha.setIngredients("2 cups wheat flour\n3 potatoes");

        RecipeEntity chutney = new RecipeEntity("Mint Coriander Chutney", "Mom", "Side Dish", "");
        chutney.setId(2);

        RecipeEntity raita = new RecipeEntity("Cucumber Raita", "Mom", "Side Dish", "");
        raita.setId(3);

        List<SmartPairingAndSwapUtil.PairingSuggestion> pairings =
                SmartPairingAndSwapUtil.suggestPairings(paratha, Arrays.asList(paratha, chutney, raita));

        assertFalse(pairings.isEmpty());
        assertTrue("First pairing should match vault", pairings.get(0).isInVault());
        for (SmartPairingAndSwapUtil.PairingSuggestion p : pairings) {
            assertTrue("Must not suggest the open recipe itself", p.matchedRecipeId != 1);
        }
    }

    @Test
    public void findMatchingGrainSwaps_detectsMaidaWhiteRiceAndSugar() {
        List<SmartPairingAndSwapUtil.GrainSwap> swaps =
                SmartPairingAndSwapUtil.findMatchingGrainSwaps("1 cup maida\n1 cup white rice\n2 tbsp sugar");
        assertTrue(swaps.size() >= 3);
        assertTrue(SmartPairingAndSwapUtil.getAllGrainSwaps().size() >= 7);
        assertTrue(SmartPairingAndSwapUtil.findMatchingGrainSwaps("salt and water").isEmpty());
    }

    @Test
    public void calculateMealSlotPacing_detectsBalancedLightMorningAndHeavyDinner() {
        SmartPairingAndSwapUtil.MealSlotPacing empty =
                SmartPairingAndSwapUtil.calculateMealSlotPacing(0, 0, 0, 0, 0, 0, 0, 0);
        assertEquals("empty", empty.adviceCode);

        SmartPairingAndSwapUtil.MealSlotPacing balanced =
                SmartPairingAndSwapUtil.calculateMealSlotPacing(500, 700, 200, 600, 22, 30, 8, 25);
        assertEquals(25, balanced.breakfastPct);
        assertEquals(35, balanced.lunchPct);
        assertEquals(10, balanced.snacksPct);
        assertEquals(30, balanced.dinnerPct);
        assertEquals("balanced", balanced.adviceCode);

        SmartPairingAndSwapUtil.MealSlotPacing lightMorning =
                SmartPairingAndSwapUtil.calculateMealSlotPacing(120, 700, 200, 600, 4, 28, 6, 25);
        assertEquals("light_morning", lightMorning.adviceCode);

        SmartPairingAndSwapUtil.MealSlotPacing heavyDinner =
                SmartPairingAndSwapUtil.calculateMealSlotPacing(400, 450, 100, 950, 18, 20, 4, 30);
        assertEquals("heavy_dinner", heavyDinner.adviceCode);

        SmartPairingAndSwapUtil.MealSlotPacing lowProtMorning =
                SmartPairingAndSwapUtil.calculateMealSlotPacing(350, 650, 200, 550, 6, 25, 8, 22);
        assertEquals("low_protein_morning", lowProtMorning.adviceCode);
    }

    @Test
    public void computeComparisonSummary_calculatesPerServingAndCumulativeSavings() {
        SmartPairingAndSwapUtil.RestaurantComparison comp =
                new SmartPairingAndSwapUtil.RestaurantComparison(1, 680, 320.0, 95.0, 4);
        SmartPairingAndSwapUtil.ComparisonSummary summary =
                SmartPairingAndSwapUtil.computeComparisonSummary(340, comp);
        assertTrue(summary.hasData);
        assertEquals(340, summary.caloriesSavedPerServing);
        assertEquals(50, summary.caloriesSavedPercent);
        assertEquals(225.0, summary.moneySavedPerServing, 0.01);
        assertEquals(1360, summary.totalCaloriesSaved);
        assertEquals(900.0, summary.totalMoneySaved, 0.01);

        SmartPairingAndSwapUtil.ComparisonSummary none =
                SmartPairingAndSwapUtil.computeComparisonSummary(250, null);
        assertFalse(none.hasData);
    }

    @Test
    public void sampleRecipeImages_countsAll58BundledPhotos() {
        assertEquals(58, SampleRecipeImages.count());
        assertTrue(SampleRecipeImages.resolveResId("res://sample_dal_tadka") != 0);
        assertTrue(SampleRecipeImages.resolveResId("res://sample_chicken_biryani") != 0);
        assertTrue(SampleRecipeImages.resolveResId("res://sample_rohu_fish_curry") != 0);
        assertEquals(0, SampleRecipeImages.resolveResId("https://example.com/photo.jpg"));
    }
}
