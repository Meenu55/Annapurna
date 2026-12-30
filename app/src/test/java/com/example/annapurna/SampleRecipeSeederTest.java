// SPDX-License-Identifier: MIT
package com.example.annapurna;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SampleRecipeSeederTest {

    @Test
    public void createStarterRecipes_returns58AuthenticRecipesWithoutKandaBatata() {
        List<RecipeEntity> recipes = SampleRecipeSeeder.createStarterRecipes();
        assertEquals(58, recipes.size());

        Set<String> seenNames = new HashSet<>();
        int nonVegCount = 0;
        int eggCount = 0;
        int fishOrSeafoodCount = 0;
        int vegCount = 0;
        int beverageCount = 0;

        for (RecipeEntity recipe : recipes) {
            String lowerName = recipe.getName().toLowerCase(Locale.ROOT);
            assertFalse("Kanda Batata must be removed", lowerName.contains("kanda batata"));
            assertTrue("Duplicate starter recipe: " + recipe.getName(), seenNames.add(lowerName));

            String tags = recipe.getDietaryTags() != null
                    ? recipe.getDietaryTags().toLowerCase(Locale.ROOT)
                    : "";
            if ("Beverages".equals(recipe.getCategory())) {
                beverageCount++;
            } else if (tags.contains("non vegetarian")) {
                nonVegCount++;
                if (tags.contains("egg")) eggCount++;
                if (tags.contains("fish") || tags.contains("seafood")) fishOrSeafoodCount++;
            } else {
                vegCount++;
            }
        }

        assertTrue("Expected at least 25 veg dishes, got " + vegCount, vegCount >= 25);
        assertTrue("Expected at least 15 non-veg/egg dishes, got " + nonVegCount, nonVegCount >= 15);
        assertTrue("Expected egg dishes in starters", eggCount >= 4);
        assertTrue("Expected fish/seafood dishes in starters", fishOrSeafoodCount >= 3);
        assertTrue("Expected at least 8 beverages, got " + beverageCount, beverageCount >= 8);
    }

    @Test
    public void createStarterRecipes_containsCompleteNutritionImagesAndMetadata() {
        List<RecipeEntity> recipes = SampleRecipeSeeder.createStarterRecipes();

        for (RecipeEntity recipe : recipes) {
            String label = recipe.getName();
            assertNotNull(label);
            assertFalse(label.trim().isEmpty());
            assertFalse("Missing chef for " + label, recipe.getChef().trim().isEmpty());
            assertFalse("Missing category for " + label, recipe.getCategory().trim().isEmpty());
            assertFalse("Missing ingredients for " + label, recipe.getIngredients().trim().isEmpty());
            assertFalse("Missing instructions for " + label, recipe.getInstructions().trim().isEmpty());
            assertFalse("Missing calories for " + label, recipe.getCalories().trim().isEmpty());
            assertFalse("Missing protein for " + label, recipe.getProtein().trim().isEmpty());
            assertFalse("Missing carbs for " + label, recipe.getCarbs().trim().isEmpty());
            assertFalse("Missing fats for " + label, recipe.getFats().trim().isEmpty());
            assertFalse("Missing fiber for " + label, recipe.getFiber().trim().isEmpty());
            assertFalse("Missing sugar for " + label, recipe.getSugar().trim().isEmpty());
            assertFalse("Missing sodium for " + label, recipe.getSodium().trim().isEmpty());
            assertFalse("Missing saturatedFat for " + label, recipe.getSaturatedFat().trim().isEmpty());
            assertFalse("Missing servingWeightGrams for " + label, recipe.getServingWeightGrams().trim().isEmpty());
            assertEquals("ifct_curated", recipe.getNutritionSource());
            assertFalse("Missing cookware for " + label, recipe.getCookware().trim().isEmpty());
            assertFalse("Missing dietaryTags for " + label, recipe.getDietaryTags().trim().isEmpty());
            assertFalse("Missing yieldText for " + label, recipe.getYieldText().trim().isEmpty());
            assertTrue("Servings must be positive for " + label, recipe.getServings() > 0);
            assertTrue("Missing bundled photo URI for " + label,
                    recipe.getThumbnailUrl() != null && recipe.getThumbnailUrl().startsWith(SampleRecipeImages.URI_PREFIX));
            assertTrue("Unresolved drawable for " + label + " (" + recipe.getThumbnailUrl() + ")",
                    SampleRecipeImages.resolveResId(recipe.getThumbnailUrl()) != 0);
        }
    }

    @Test
    public void hindiAndMarathiStartersStayLocalizedWithCanonicalCategories() {
        String[] langs = {"hi", "mr", "gu", "ta", "bn"};
        List<RecipeEntity> english = SampleRecipeSeeder.createStarterRecipes("en");
        for (String lang : langs) {
            List<RecipeEntity> localized = SampleRecipeSeeder.createStarterRecipes(lang);
            assertEquals("Expected 58 starters for " + lang, 58, localized.size());
            for (int i = 0; i < localized.size(); i++) {
                assertEquals(english.get(i).getCategory(), localized.get(i).getCategory());
                assertEquals(english.get(i).getDifficulty(), localized.get(i).getDifficulty());
                assertEquals(english.get(i).getThumbnailUrl(), localized.get(i).getThumbnailUrl());
                assertFalse(localized.get(i).getName().trim().isEmpty());
            }
        }
    }
}
