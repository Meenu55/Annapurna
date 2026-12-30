// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReceiptOcrAndCookingCraftTest {

    @Test
    public void receiptPhotoOcrDownsamplesSafely() {
        assertEquals(1, ReceiptPhotoOcrHelper.computeInSampleSize(1200, 900, 1600));
        assertEquals(2, ReceiptPhotoOcrHelper.computeInSampleSize(3200, 2400, 1600));
        assertEquals(4, ReceiptPhotoOcrHelper.computeInSampleSize(6400, 4800, 1600));
    }

    @Test
    public void cookingCraftAndPantryCoversAllHelpers() {
        double ratio = CookingCraftAndPantryUtil.computePanScaleFactor(
                "round", 8.0, 0.0, "square", 9.0, 0.0);
        assertTrue(ratio > 1.5 && ratio < 1.7);

        assertEquals(4, CookingCraftAndPantryUtil.getAltitudeHumidityHints(2000, true).size());
        assertTrue(CookingCraftAndPantryUtil.getAltitudeHumidityHints(100, false).isEmpty());

        assertFalse(CookingCraftAndPantryUtil.findFlavorRescueTips("too salty").isEmpty());
        assertFalse(CookingCraftAndPantryUtil.findFlavorRescueTips("too spicy").isEmpty());
        assertTrue(CookingCraftAndPantryUtil.buildSpiceScalingWarning(2.5).contains("1.5x"));
        assertTrue(CookingCraftAndPantryUtil.buildSpiceScalingWarning(1.0).isEmpty());

        List<String> garnish = CookingCraftAndPantryUtil.extractGarnishChecklist("coriander, lemon, ghee");
        assertEquals(3, garnish.size());
        assertTrue(CookingCraftAndPantryUtil.getStorageTip("coriander").contains("paper towel"));

        PantryItemEntity dhaniya = new PantryItemEntity("Dhaniya", "1 bunch");
        PantryItemEntity coriander = new PantryItemEntity("Coriander leaves", "1 bunch");
        Map<String, List<PantryItemEntity>> dupes =
                CookingCraftAndPantryUtil.findPantryDuplicateGroups(Arrays.asList(dhaniya, coriander));
        assertEquals(1, dupes.size());
        assertTrue(dupes.containsKey("coriander"));

        Context context = RuntimeEnvironment.getApplication();
        CookingCraftAndPantryUtil.addMonthlySpend(context, "2026-12", 450.5);
        CookingCraftAndPantryUtil.addMonthlySpend(context, "2026-12", 149.5);
        assertEquals(600.0, CookingCraftAndPantryUtil.getMonthlySpend(context, "2026-12"), 0.05);

        CookingCraftAndPantryUtil.addFreezerEntry(
                context, new CookingCraftAndPantryUtil.StashEntry("Tomato Puree", 100L, 30));
        assertEquals("Tomato Puree", CookingCraftAndPantryUtil.listFreezerEntries(context).get(0).name);

        CookingCraftAndPantryUtil.addOpenedJar(
                context, new CookingCraftAndPantryUtil.StashEntry("Coconut Milk", 200L, 4));
        assertEquals("Coconut Milk", CookingCraftAndPantryUtil.listOpenedJars(context).get(0).name);

        RecipeEntity paneer = new RecipeEntity("Paneer Curry", "Home", "Main Course", "");
        paneer.setIngredients("paneer, tomato, onion");
        assertTrue(CookingCraftAndPantryUtil.matchesExclusionSearch(paneer, "paneer -peanut"));
        assertFalse(CookingCraftAndPantryUtil.matchesExclusionSearch(paneer, "paneer -onion"));
        assertFalse(CookingCraftAndPantryUtil.matchesExclusionSearch(paneer, "paneer without tomato"));

        WebRecipeParserUtil.ParsedWebRecipe wa = CookingCraftAndPantryUtil.parseWhatsAppRecipeText(
                "Mom Dal\nIngredients\n1 cup dal\nMethod\nBoil and temper");
        assertEquals("Mom Dal", wa.name);
        assertTrue(wa.ingredients.contains("1 cup dal"));
        assertTrue(wa.instructions.contains("Boil and temper"));

        GroceryItemEntity item = new GroceryItemEntity("Milk", "Manual");
        assertTrue(CookingCraftAndPantryUtil.toGroceryCsv(Collections.singletonList(item))
                .contains("\"Milk\",\"\",\"Dairy\",false"));
        assertTrue(CookingCraftAndPantryUtil.toPantryCsv(Collections.singletonList(dhaniya))
                .contains("\"Dhaniya\",\"1 bunch\",true"));

        String mono = RecipePrintHelper.buildMonochromePrintableHtml(paneer, 2);
        assertTrue(mono.contains("color:#000000;"));
        assertFalse(mono.contains("color:#8a3b00;"));
    }
}
