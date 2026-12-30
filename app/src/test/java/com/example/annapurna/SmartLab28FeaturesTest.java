// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SmartLab28FeaturesTest {

    private static RecipeEntity makeRecipe(
            int id, String name, String category, String ingredients, String instructions,
            int prepMin, int cookMin, String cal, String prot, String carbs, String fats, String fiber) {
        RecipeEntity r = new RecipeEntity(name, "Home", category, "");
        r.setId(id);
        r.setIngredients(ingredients);
        r.setInstructions(instructions);
        r.setPrepTimeMinutes(prepMin);
        r.setCookTimeMinutes(cookMin);
        r.setServings(2);
        r.setCalories(cal);
        r.setProtein(prot);
        r.setCarbs(carbs);
        r.setFats(fats);
        r.setFiber(fiber);
        return r;
    }

    @Test
    public void testAdaptiveGuidanceCookingAndChapters() {
        RecipeEntity r = makeRecipe(1, "Dal Tadka", "Dal",
                "1 cup toor dal\n1 onion\n2 tsp ghee\n1 tsp cumin",
                "1. Soak and simmer dal for 20 minutes.\n"
                        + "2. Chop onion and garlic while simmering.\n"
                        + "3. Heat ghee and temper cumin until golden.",
                10, 25, "260", "14", "34", "7", "8");

        // #1 Parallel schedule
        AdaptiveGuidanceAndCookingEngine.ParallelSchedule sched =
                AdaptiveGuidanceAndCookingEngine.buildSingleRecipeParallelSchedule(r);
        assertEquals(3, sched.entries.size());
        assertFalse(sched.entries.get(0).summary.startsWith("1."));
        assertTrue(sched.parallelMinutes <= sched.serialMinutes);

        // #2 Environment adjustment
        AdaptiveGuidanceAndCookingEngine.EnvironmentAdjustment env =
                AdaptiveGuidanceAndCookingEngine.adjustRecipeForEnvironment(r, 2000, false);
        assertTrue(env.adjustedCookMinutes > 25);
        assertFalse(env.notes.isEmpty());

        // #3 Doneness cues
        List<AdaptiveGuidanceAndCookingEngine.DonenessCue> cues =
                AdaptiveGuidanceAndCookingEngine.detectDonenessCues("Saute onion until golden brown and temper cumin.");
        assertTrue(cues.size() >= 2);

        // #4 Heat zone coach
        AdaptiveGuidanceAndCookingEngine.HeatZoneAdvice heatLow =
                AdaptiveGuidanceAndCookingEngine.suggestHeatZone("Simmer gently on low flame for 15 minutes");
        assertEquals("Low", heatLow.flameLevel);
        AdaptiveGuidanceAndCookingEngine.HeatZoneAdvice heatHigh =
                AdaptiveGuidanceAndCookingEngine.suggestHeatZone("Bring water to a rolling boil");
        assertEquals("High", heatHigh.flameLevel);

        // #5 Leftover safety
        RecipeEntity rice = makeRecipe(2, "Chicken Biryani", "Rice", "rice\nchicken", "cook", 20, 35,
                "480", "24", "56", "16", "3");
        AdaptiveGuidanceAndCookingEngine.LeftoverSafetyAdvice safety =
                AdaptiveGuidanceAndCookingEngine.adviseLeftoverCoolingAndReheating(rice);
        assertEquals(2, safety.fridgeDays);

        // #6 Preheat guide
        AdaptiveGuidanceAndCookingEngine.PreheatEstimate pre =
                AdaptiveGuidanceAndCookingEngine.estimateCookwarePreheat("Cast Iron", "mustard oil");
        assertEquals("Cast Iron", pre.cookware);
        assertTrue(pre.oilGuard.toLowerCase().contains("mustard"));

        // #27 Chapters
        List<String> tsSteps = Arrays.asList("[00:15] Prep dough", "[02:30] Cook on tawa");
        List<AdaptiveGuidanceAndCookingEngine.CookingChapter> chapters =
                AdaptiveGuidanceAndCookingEngine.buildCookingModeChapters(r, tsSteps);
        assertEquals(2, chapters.size());
        assertEquals("00:15", chapters.get(0).timestampText);
    }

    @Test
    public void testMealPlanningAndPantryEngines() {
        Context ctx = RuntimeEnvironment.getApplication();
        long now = 1_700_000_000_000L;

        RecipeEntity paneer = makeRecipe(1, "Palak Paneer", "Curry",
                "200g paneer\n200g spinach\n1 tsp curd", "Cook spinach and simmer paneer.",
                10, 20, "340", "22", "12", "22", "5");
        RecipeEntity rajma = makeRecipe(2, "Rajma Masala", "Curry",
                "1 cup rajma\n2 tomatoes", "Soak rajma overnight 8 hours and pressure cook.",
                15, 30, "320", "16", "48", "6", "11");
        RecipeEntity chicken = makeRecipe(3, "Chicken Curry", "Main",
                "300g chicken", "Cook chicken.", 10, 25, "410", "32", "8", "24", "2");
        List<RecipeEntity> vault = Arrays.asList(paneer, rajma, chicken);

        // #7 Macro budget auto filler
        List<SmartMealPlanningAndPantryEngine.MacroAutoFillCandidate> fills =
                SmartMealPlanningAndPantryEngine.findMacroBudgetAutoFill(vault, 360, 20, 6, 2);
        assertFalse(fills.isEmpty());
        assertEquals("Palak Paneer", fills.get(0).recipe.getName());

        // #8 Zero decision week
        SmartMealPlanningAndPantryEngine.WeekConstraints wc =
                new SmartMealPlanningAndPantryEngine.WeekConstraints(
                        new HashSet<>(Arrays.asList("Tuesday", "Thursday")), 35, 20, true);
        PantryItemEntity expSpinach = new PantryItemEntity("spinach", "200g", now + 86_400_000L);
        RecipeEntity chutney = makeRecipe(4, "Coconut Chutney", "Side Dish",
                "1 cup coconut", "Blend.", 5, 0, "80", "2", "6", "6", "2");
        List<MealPlanEntity> week = SmartMealPlanningAndPantryEngine.generateZeroDecisionWeek(
                Arrays.asList(paneer, rajma, chicken, chutney), Collections.singletonList(expSpinach), wc, now);
        assertEquals(14, week.size());
        for (MealPlanEntity mp : week) {
            assertFalse(mp.getRecipeName().toLowerCase().contains("chutney"));
            if ("Tuesday".equals(mp.getDayOfWeek()) || "Thursday".equals(mp.getDayOfWeek())) {
                assertFalse(mp.getRecipeName().toLowerCase().contains("chicken"));
            }
        }

        // #9 Protein diversity
        Map<Integer, RecipeEntity> byId = new HashMap<>();
        for (RecipeEntity r : vault) byId.put(r.getId(), r);
        SmartMealPlanningAndPantryEngine.ProteinDiversityReport div =
                SmartMealPlanningAndPantryEngine.auditWeeklyProteinDiversity(week, byId);
        assertTrue(div.familiesCovered.size() >= 2);
        assertFalse(div.pairingNotes.isEmpty());

        // #10 Festival filter
        List<RecipeEntity> jainHits = SmartMealPlanningAndPantryEngine.filterRecipesForFestivalMode(
                vault, SmartMealPlanningAndPantryEngine.FestivalMode.JAIN);
        assertNotNull(jainHits);

        // #11 Carryover planner
        List<MealPlanEntity> sampleDay = Collections.singletonList(
                new MealPlanEntity("Monday", "Dinner", 2, "Rajma Masala"));
        List<SmartMealPlanningAndPantryEngine.CarryoverSuggestion> carry =
                SmartMealPlanningAndPantryEngine.planCarryoverMeals(sampleDay, byId);
        assertEquals(1, carry.size());
        assertEquals("Tuesday", carry.get(0).nextDay);

        // #12 Overnight prep nudge
        List<String> prep = SmartMealPlanningAndPantryEngine.buildOvernightPrepChecklist(sampleDay, byId);
        assertEquals(1, prep.size());

        // #13 Pantry health score
        SmartMealPlanningAndPantryEngine.recordPantryOutcome(ctx, "Cilantro", true);
        SmartMealPlanningAndPantryEngine.recordPantryOutcome(ctx, "Milk", false);
        SmartMealPlanningAndPantryEngine.recordPantryOutcome(ctx, "Milk", false);
        SmartMealPlanningAndPantryEngine.PantryHealthReport health =
                SmartMealPlanningAndPantryEngine.computePantryHealthScore(ctx, Collections.emptyList(), now);
        assertTrue(health.scoreOutOf100 > 0 && health.scoreOutOf100 <= 100);
        assertFalse(health.topWastedItems.isEmpty());

        // #14 Pack size optimizer
        SmartMealPlanningAndPantryEngine.PackSizeRecommendation pack =
                SmartMealPlanningAndPantryEngine.optimizeGroceryPackSize("Paneer", 300, 200, 90, 1000, 380, 10);
        assertTrue(pack.spoilageRisk);
        assertEquals("Small pack", pack.recommendedPack);

        // #15 Pantry aware substitute ranker
        PantryItemEntity curd = new PantryItemEntity("curd", "200g");
        List<SmartMealPlanningAndPantryEngine.RankedSubstitute> subs =
                SmartMealPlanningAndPantryEngine.rankPantryAwareSubstitutes("cream", Collections.singletonList(curd));
        assertNotNull(subs);

        // #16 Reorder lead time
        SmartMealPlanningAndPantryEngine.ReorderAdvice reorder =
                SmartMealPlanningAndPantryEngine.predictReorderForShoppingDay(
                        ctx, "Milk", Calendar.SUNDAY, now - (6L * 86_400_000L), now);
        assertTrue(reorder.buyOnNextTrip);
    }

    @Test
    public void testNutritionHabitsVaultQualityAndGlossary() {
        Context ctx = RuntimeEnvironment.getApplication();
        long now = 1_700_000_000_000L;

        RecipeEntity spicy = makeRecipe(1, "Instant Chaat Noodles", "Snack",
                "1 pack instant noodles\n1 tbsp soy sauce\n1 tsp chaat masala\n1 cup salt\n200g paneer",
                "Marinate with oil then deep fry and finish with drizzle ghee and red chili.",
                5, 15, "550", "10", "70", "24", "2");
        spicy.setCookCount(4);
        spicy.setLastCookedAtMillis(now - 86_400_000L);
        spicy.setFavorite(true);
        spicy.setSodium("900");

        RecipeEntity quickVeg = makeRecipe(2, "Quick Paneer Bhurji", "Sabzi",
                "200g paneer\n1 onion\n1 tsp haldi\n1 pinch hing",
                "Heat oil, add hing and haldi, saute onion, crumble paneer and cook.",
                5, 12, "320", "22", "8", "22", "3");
        quickVeg.setLastCookedAtMillis(0L);
        quickVeg.setFavorite(true);

        List<RecipeEntity> vault = Arrays.asList(spicy, quickVeg);

        // #17 Freeform meal note logger
        SmartNutritionAndHabitsEngine.LoggedMealEstimate log =
                SmartNutritionAndHabitsEngine.parseAndLogMealNote("ate 2 aloo paratha with curd", vault);
        assertTrue(log.totalCalories > 500);
        assertEquals(2, log.matchedItems.size());

        // #18 Taste drift
        SmartNutritionAndHabitsEngine.TasteDriftReport drift =
                SmartNutritionAndHabitsEngine.analyzeTasteDrift(vault, now);
        assertEquals("Snack", drift.dominantCategory);
        assertEquals(1, drift.forgottenFavorites.size());

        // #19 Satiety & GL
        SmartNutritionAndHabitsEngine.SatietyAndGlycemicEstimate gl =
                SmartNutritionAndHabitsEngine.estimateSatietyAndGlycemicLoad(spicy);
        assertEquals("High GL", gl.glycemicLoadBadge);

        // #20 Sodium & hidden oil spotter
        SmartNutritionAndHabitsEngine.SodiumAndOilReport so =
                SmartNutritionAndHabitsEngine.spotSodiumAndHiddenOil(spicy);
        assertTrue(so.sodiumBoosters.size() >= 2);
        assertTrue(so.oilStages.size() >= 2);

        // #21 Household profiles
        List<SmartNutritionAndHabitsEngine.MemberProfile> profiles = Arrays.asList(
                new SmartNutritionAndHabitsEngine.MemberProfile("Kids", true, false, false, false),
                new SmartNutritionAndHabitsEngine.MemberProfile("Dad", false, true, true, true));
        SmartNutritionAndHabitsEngine.saveHouseholdProfiles(ctx, profiles);
        assertEquals(2, SmartNutritionAndHabitsEngine.loadHouseholdProfiles(ctx).size());
        List<String> tweaks = SmartNutritionAndHabitsEngine.annotateRecipeForProfiles(spicy, profiles);
        assertEquals(2, tweaks.size());

        // #22 Hydration cue
        Map<Integer, RecipeEntity> byId = new HashMap<>();
        byId.put(1, spicy);
        SmartNutritionAndHabitsEngine.HydrationCue hydro =
                SmartNutritionAndHabitsEngine.estimateHydrationAndFiberCue(
                        Collections.singletonList(new MealPlanEntity("Monday", "Lunch", 1, spicy.getName())),
                        byId, true, 4);
        assertEquals(10, hydro.targetGlasses);
        assertEquals(6, hydro.remainingGlasses);

        // #23 Prerequisite check
        SmartVaultQualityAndGlossaryEngine.PrerequisiteReport pre =
                SmartVaultQualityAndGlossaryEngine.checkStepPrerequisites(spicy);
        assertTrue(pre.unusedListedIngredients.contains("paneer"));

        // #24 Quantity outlier check
        List<String> outliers = SmartVaultQualityAndGlossaryEngine.detectQuantityOutliers(spicy);
        assertFalse(outliers.isEmpty());

        // #25 Vault health audit
        SmartVaultQualityAndGlossaryEngine.VaultHealthReport vh =
                SmartVaultQualityAndGlossaryEngine.auditVaultHealth(vault);
        assertEquals(2, vh.totalRecipes);
        assertTrue(vh.issues.size() >= 2);

        // #26 Structured NL Vault Q&A
        List<RecipeEntity> qa = SmartVaultQualityAndGlossaryEngine.answerNaturalVaultQuery(
                "quick high protein paneer", vault, now);
        assertEquals(1, qa.size());
        assertEquals("Quick Paneer Bhurji", qa.get(0).getName());

        // #28 Multilingual glossary
        List<SmartVaultQualityAndGlossaryEngine.GlossaryEntry> glossary =
                SmartVaultQualityAndGlossaryEngine.findGlossaryTerms("Add bhindi, hing, and kokum.");
        assertEquals(3, glossary.size());
        assertEquals("भिंडी", glossary.get(0).labelForLocale("hi"));
        assertTrue(glossary.get(0).fullCardText().contains("BN:"));
    }
}
