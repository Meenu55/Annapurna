// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MealPlannerAndGroceryTest {

    @Test
    public void groceryCsvIncludesPurchasedItemsAndEscapesSpecialCharacters() {
        GroceryItemEntity milk = new GroceryItemEntity("Milk 500ml", "Manual");
        milk.setPurchased(true);
        GroceryItemEntity rice = new GroceryItemEntity("2 kg Rice", "Dinner");
        GroceryItemEntity other = new GroceryItemEntity("आम, \"ripe\"\nfruit", "Manual");

        assertEquals("Item Name,Quantity,Category,Purchased\r\n"
                        + "\"Milk\",\"500ml\",\"Dairy\",true\r\n"
                        + "\"Rice\",\"2 kg\",\"Grains & Pulses\",false\r\n"
                        + "\"आम, \"\"ripe\"\"\nfruit\",\"\",\"General\",false\r\n",
                CookingCraftAndPantryUtil.toGroceryCsv(Arrays.asList(milk, rice, other)));
    }

    @Test
    public void groceryCsvEmptyListHasOnlyTheHeader() {
        assertEquals("Item Name,Quantity,Category,Purchased\r\n",
                CookingCraftAndPantryUtil.toGroceryCsv(Collections.emptyList()));
    }

    @Test
    public void groceryCsvTreatsFormulaLikeNamesAsText() {
        GroceryItemEntity item = new GroceryItemEntity("=1+1", "Manual");
        assertTrue(CookingCraftAndPantryUtil.toGroceryCsv(Collections.singletonList(item))
                .contains("\"'=1+1\",\"\",\"General\",false"));
    }

    @Test
    public void testGroceryItemEntityCreation() {
        GroceryItemEntity item = new GroceryItemEntity("Paneer 200g", "Paneer Tikka");
        assertEquals("Paneer 200g", item.getName());
        assertEquals("Paneer Tikka", item.getSource());
        assertFalse(item.isPurchased());
        assertTrue(item.getTimestamp() > 0);

        item.setPurchased(true);
        assertTrue(item.isPurchased());
    }

    @Test
    public void testMealPlanEntityCreation() {
        MealPlanEntity plan = new MealPlanEntity("Monday", "Breakfast", 10, "Poha");
        assertEquals("Monday", plan.getDayOfWeek());
        assertEquals("Breakfast", plan.getMealType());
        assertEquals(10, plan.getRecipeId());
        assertEquals("Poha", plan.getRecipeName());
    }

    @Test
    public void testPantryItemEntityCreation() {
        PantryItemEntity pantry = new PantryItemEntity("Turmeric", "100g");
        assertEquals("Turmeric", pantry.getName());
        assertEquals("100g", pantry.getQuantity());
        assertTrue(pantry.isAvailable());

        pantry.setAvailable(false);
        assertFalse(pantry.isAvailable());
    }
}
