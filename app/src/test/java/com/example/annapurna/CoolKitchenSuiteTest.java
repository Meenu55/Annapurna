// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class CoolKitchenSuiteTest {

    @Test
    public void testProblemSolversTimelineRescuePanFermentationAndSpice() {
        List<KitchenProblemSolversUtil.TimelineEntry> timeline =
                KitchenProblemSolversUtil.buildDinnerFinishTimeline(Arrays.asList(
                        new KitchenProblemSolversUtil.DishTiming("Dal Tadka", 40),
                        new KitchenProblemSolversUtil.DishTiming("Jeera Rice", 20)
                ), 20, 0);
        assertEquals("Dal Tadka", timeline.get(0).dishName);
        assertEquals("19:20", timeline.get(0).startTime);
        assertEquals("19:40", timeline.get(1).startTime);

        KitchenProblemSolversUtil.RescueTip tip = KitchenProblemSolversUtil.findKitchenRescueTip("salty");
        assertNotNull(tip);
        assertTrue(tip.fix.toLowerCase().contains("potato"));

        KitchenProblemSolversUtil.PanSpec round8 =
                new KitchenProblemSolversUtil.PanSpec(KitchenProblemSolversUtil.PanShape.ROUND, 8, 8);
        KitchenProblemSolversUtil.PanSpec square8 =
                new KitchenProblemSolversUtil.PanSpec(KitchenProblemSolversUtil.PanShape.SQUARE, 8, 8);
        assertTrue(KitchenProblemSolversUtil.convertPanScaleFactor(round8, square8) > 1.2);

        assertEquals("6 to 8 hours", KitchenProblemSolversUtil.getFermentationTimingHours("Idli batter", "warm"));
        assertTrue(KitchenProblemSolversUtil.OIL_SMOKE_POINTS_GUIDE.contains("Ghee: 250 C"));

        Map<String, Double> garam = KitchenProblemSolversUtil.scaleSpiceBlend("Garam Masala", 100.0);
        Double coriander = garam.get("Coriander seeds");
        assertNotNull(coriander);
        assertEquals(32.0, coriander, 0.01);
        assertTrue(KitchenProblemSolversUtil.formatSpiceBlend("Chai Masala", 50.0).contains("Green cardamom"));
    }

    @Test
    public void testZeroWasteShelfLifeSpotlightLeftoversRestockAndSeason() {
        Context ctx = RuntimeEnvironment.getApplication();
        assertEquals(7, ZeroWasteAndSeasonalUtil.suggestShelfLifeDays("Fresh Malai Paneer"));
        assertEquals(5, ZeroWasteAndSeasonalUtil.suggestShelfLifeDays("Coriander bunch"));

        RecipeEntity r1 = new RecipeEntity("Palak Paneer", "Chef", "Main Course", "");
        r1.setIngredients("250g paneer\n1 bunch palak");
        RecipeEntity r2 = new RecipeEntity("Plain Toast", "Chef", "Breakfast", "");
        r2.setIngredients("2 slices bread");
        List<PantryItemEntity> expiring = Arrays.asList(
                new PantryItemEntity("paneer", "250g"),
                new PantryItemEntity("palak", "1 bunch")
        );
        RecipeEntity spotlight = ZeroWasteAndSeasonalUtil.findUseFirstSpotlightRecipe(
                Arrays.asList(r1, r2), expiring);
        assertNotNull(spotlight);
        assertEquals("Palak Paneer", spotlight.getName());

        assertTrue(ZeroWasteAndSeasonalUtil.suggestLeftoverIdeas("cooked rice").contains("Lemon rice"));
        assertTrue(ZeroWasteAndSeasonalUtil.getSeasonalProduceForMonth(12).contains("Methi"));

        long day = 24L * 60L * 60L * 1000L;
        ZeroWasteAndSeasonalUtil.recordPurchaseTimestamp(ctx, "Milk", 0L);
        ZeroWasteAndSeasonalUtil.recordPurchaseTimestamp(ctx, "Milk", 2L * day);
        ZeroWasteAndSeasonalUtil.recordPurchaseTimestamp(ctx, "Milk", 4L * day);
        assertEquals(2, ZeroWasteAndSeasonalUtil.estimateRestockIntervalDays(ctx, "milk"));
    }

    @Test
    public void testHostingMiseEnPlaceBaseLinksTasteAndJournal() {
        Context ctx = RuntimeEnvironment.getApplication();
        RecipeEntity a = new RecipeEntity("Aloo Gobi", "Chef", "Main Course", "");
        a.setId(1);
        RecipeEntity b = new RecipeEntity("Aloo Matar", "Chef", "Main Course", "");
        b.setId(2);
        RecipeEntity c = new RecipeEntity("Bhindi Fry", "Chef", "Main Course", "");
        c.setId(3);
        List<RecipeEntity> rotation = HostingPrepAndJournalUtil.buildBalancedTiffinRotation(Arrays.asList(a, b, c));
        assertEquals(3, rotation.size());
        assertEquals("Bhindi Fry", rotation.get(1).getName());

        HostingPrepAndJournalUtil.GuestMenuQuantities qty =
                HostingPrepAndJournalUtil.calculateGuestPartyQuantities(10, 4);
        assertTrue(qty.rotis >= 30);
        assertTrue(qty.paneerGrams >= 1000);

        Map<String, List<String>> stations = HostingPrepAndJournalUtil.buildMiseEnPlaceChecklist(
                Arrays.asList("2 onions finely chopped", "1 cup soaked cashews"),
                Collections.singletonList("Saute onions in ghee")
        );
        List<String> chop = stations.get("Chop and wash");
        List<String> soak = stations.get("Soak and grind");
        List<String> stove = stations.get("Stove and finish");
        assertNotNull(chop);
        assertNotNull(soak);
        assertNotNull(stove);
        assertEquals(1, chop.size());
        assertEquals(1, soak.size());
        assertEquals(1, stove.size());

        HostingPrepAndJournalUtil.saveBaseRecipeLink(ctx, 10, 3);
        assertEquals(Integer.valueOf(3), HostingPrepAndJournalUtil.loadBaseRecipeLinks(ctx, 10).get(0));

        HostingPrepAndJournalUtil.saveTasteProfile(ctx, 10, new HostingPrepAndJournalUtil.TasteProfile(4, 5, 2, 1));
        HostingPrepAndJournalUtil.TasteProfile tp = HostingPrepAndJournalUtil.loadTasteProfile(ctx, 10);
        assertEquals(4, tp.spice);
        assertEquals(5, tp.richness);

        HostingPrepAndJournalUtil.addJournalEntry(ctx, 10, "Less salt next time", 1000L);
        assertEquals("Less salt next time", HostingPrepAndJournalUtil.loadJournalEntries(ctx, 10).get(0));
    }

    @Test
    public void testPrintableKeepsakesHtmlGenerators() {
        Map<String, List<String>> aisles = new LinkedHashMap<>();
        aisles.put("Produce", Arrays.asList("Tomatoes", "Coriander"));
        String groceryHtml = PrintableKeepsakesHtmlUtil.buildPrintableGroceryChecklistHtml("Sunday Market", aisles);
        assertTrue(groceryHtml.contains("Sunday Market"));
        assertTrue(groceryHtml.contains("Coriander"));

        String labelHtml = PrintableKeepsakesHtmlUtil.buildBilingualSpiceLabelSheetHtml(
                Collections.singletonList(new PrintableKeepsakesHtmlUtil.SpiceLabel("Haldi", "Turmeric")));
        assertTrue(labelHtml.contains("Haldi"));
        assertTrue(labelHtml.contains("Turmeric"));

        RecipeEntity r = new RecipeEntity("Dal Makhani", "Mom", "Main Course", "");
        r.setIngredients("1 cup urad dal");
        r.setInstructions("Simmer overnight.");
        String binderHtml = PrintableKeepsakesHtmlUtil.buildCookbookBinderHtml(
                "Mom's Kitchen", "Shashank", Collections.singletonList(r));
        assertTrue(binderHtml.contains("Table of Contents"));
        assertTrue(binderHtml.contains("Dal Makhani"));
    }
}
