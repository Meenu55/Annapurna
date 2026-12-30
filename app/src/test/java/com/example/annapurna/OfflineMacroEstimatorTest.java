// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class OfflineMacroEstimatorTest {

    @Test
    public void normalizesEnglishAndHinglishSpokenQuantities() {
        assertEquals("2 cups rice", OfflineMacroEstimator.normalizeSpokenQuantities("two cups rice"));
        assertEquals("0.5 teaspoon salt", OfflineMacroEstimator.normalizeSpokenQuantities("half teaspoon salt"));
        assertEquals("1 chammach ghee", OfflineMacroEstimator.normalizeSpokenQuantities("ek chammach ghee"));
        assertEquals("2 katori dal", OfflineMacroEstimator.normalizeSpokenQuantities("do katori dal"));
        assertEquals("1.5 cup milk", OfflineMacroEstimator.normalizeSpokenQuantities("dedh cup milk"));
        assertEquals("0.25 paneer", OfflineMacroEstimator.normalizeSpokenQuantities("paav kilo paneer"));
        assertEquals("1/2 cup curd", OfflineMacroEstimator.normalizeSpokenQuantities("½ cup curd"));
    }

    @Test
    public void usesDensitySpecificCupWeightsAndDualUnitDedup() {
        OfflineMacroEstimator.FoodProfile flour = OfflineMacroEstimator.findFoodProfile("maida");
        OfflineMacroEstimator.FoodProfile oil = OfflineMacroEstimator.findFoodProfile("oil");
        OfflineMacroEstimator.FoodProfile spinach = OfflineMacroEstimator.findFoodProfile("palak");
        OfflineMacroEstimator.FoodProfile paneer = OfflineMacroEstimator.findFoodProfile("paneer");
        assertNotNull(flour);
        assertNotNull(oil);
        assertNotNull(spinach);
        assertNotNull(paneer);

        assertEquals(120.0, OfflineMacroEstimator.estimateGrams(1, "cup", "1 cup flour", flour), 0.1);
        assertEquals(218.0, OfflineMacroEstimator.estimateGrams(1, "cup", "1 cup oil", oil), 0.1);
        assertEquals(30.0, OfflineMacroEstimator.estimateGrams(1, "cup", "1 cup spinach", spinach), 0.1);
        assertEquals(140.0, OfflineMacroEstimator.estimateGrams(1, "cup", "1 cup paneer", paneer), 0.1);
        // Prefer explicit dual metric weight inside parentheses without double counting
        assertEquals(200.0, OfflineMacroEstimator.estimateGrams(1, "cup", "1 cup (200g) rice", flour), 0.1);
    }

    @Test
    public void handlesAliasesRawVsCookedAndDeepFryGuard() {
        assertEquals("coriander", OfflineMacroEstimator.findFoodProfile("freshly chopped dhaniya").canonicalName);
        assertEquals("curd", OfflineMacroEstimator.findFoodProfile("dahi").canonicalName);
        assertEquals("gram flour", OfflineMacroEstimator.findFoodProfile("roasted besan").canonicalName);
        assertEquals("rice raw", OfflineMacroEstimator.findFoodProfile("1 cup raw rice").canonicalName);
        assertEquals("rice cooked", OfflineMacroEstimator.findFoodProfile("1 cup cooked rice").canonicalName);
        assertTrue(OfflineMacroEstimator.isNegligibleIngredient("bay leaf"));
        assertTrue(OfflineMacroEstimator.isNegligibleIngredient("salt to taste"));

        OfflineMacroEstimator.MacroEstimate est = OfflineMacroEstimator.estimate(
                "For the gravy:\n200g paneer, cubed\n1 katori dahi\noil for deep frying\nsalt to taste\n1 mystery spice",
                "Shallow fry paneer",
                2,
                Collections.emptyMap()
        );
        assertTrue(est.caloriesPerServing > 150 && est.caloriesPerServing < 900);
        assertTrue(est.proteinPerServing > 15);
        assertFalse(est.unmatchedIngredients.isEmpty());
        assertTrue(est.matchedCount > 0);
        Context context = RuntimeEnvironment.getApplication();
        String expectedSummary = context.getResources().getQuantityString(
                R.plurals.import_tools_macro_confidence_missing_plurals,
                est.countedTotal,
                est.matchedCount,
                est.countedTotal,
                String.join(", ", est.unmatchedIngredients));
        assertEquals(expectedSummary, est.confidenceSummary(context));
    }

    @Test
    public void customIngredientOverrideWinsOverDefaults() {
        CustomIngredientStore.CustomMacroEntry custom = new CustomIngredientStore.CustomMacroEntry(
                "protein oats", 400, 25, 55, 7, 10, 50);
        Map<String, CustomIngredientStore.CustomMacroEntry> overrides =
                Collections.singletonMap("protein oats", custom);
        OfflineMacroEstimator.MacroEstimate est = OfflineMacroEstimator.estimate(
                "100g protein oats", "", 1, overrides);
        assertEquals(400.0, est.caloriesPerServing, 0.5);
        assertEquals(25.0, est.proteinPerServing, 0.5);
    }

    @Test
    public void mergesDuplicateIngredientsAcrossStages() {
        List<String> merged = OfflineMacroEstimator.mergeDuplicateIngredients(
                Arrays.asList("1 tbsp oil", "200g paneer", "2 tbsp oil"));
        assertEquals(2, merged.size());
    }
}
