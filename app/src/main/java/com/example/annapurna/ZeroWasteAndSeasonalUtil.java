// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Zero waste pantry intelligence: shelf life auto suggestions, use first
 * dinner spotlight matching, leftover makeovers, local purchase restock
 * cycle memory, and seasonal Indian produce calendars.
 */
public final class ZeroWasteAndSeasonalUtil {

    private static final String PREFS_RESTOCK = "annapurna_restock_cycles";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final Map<String, Integer> SHELF_LIFE_DAYS = new LinkedHashMap<>();

    static {
        SHELF_LIFE_DAYS.put("milk", 4);
        SHELF_LIFE_DAYS.put("dosa batter", 3);
        SHELF_LIFE_DAYS.put("idli batter", 3);
        SHELF_LIFE_DAYS.put("coriander", 5);
        SHELF_LIFE_DAYS.put("dhaniya", 5);
        SHELF_LIFE_DAYS.put("spinach", 4);
        SHELF_LIFE_DAYS.put("palak", 4);
        SHELF_LIFE_DAYS.put("curd", 5);
        SHELF_LIFE_DAYS.put("dahi", 5);
        SHELF_LIFE_DAYS.put("paneer", 7);
        SHELF_LIFE_DAYS.put("bread", 5);
        SHELF_LIFE_DAYS.put("eggs", 14);
        SHELF_LIFE_DAYS.put("tomato", 7);
        SHELF_LIFE_DAYS.put("onion", 21);
        SHELF_LIFE_DAYS.put("potato", 28);
        SHELF_LIFE_DAYS.put("toor dal", 180);
        SHELF_LIFE_DAYS.put("rice", 365);
    }

    private ZeroWasteAndSeasonalUtil() {
    }

    /**
     * Returns realistic shelf life days for common staples, or 0 when unknown.
     */
    public static int suggestShelfLifeDays(@Nullable String ingredientName) {
        if (ingredientName == null || ingredientName.trim().isEmpty()) {
            return 0;
        }
        String lower = ingredientName.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Integer> entry : SHELF_LIFE_DAYS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return 0;
    }

    /**
     * Finds the vault recipe using the largest number of soon expiring pantry items.
     */
    @Nullable
    public static RecipeEntity findUseFirstSpotlightRecipe(
            @Nullable List<RecipeEntity> recipes,
            @Nullable List<PantryItemEntity> expiringSoon
    ) {
        if (recipes == null || recipes.isEmpty() || expiringSoon == null || expiringSoon.isEmpty()) {
            return null;
        }
        RecipeEntity bestRecipe = null;
        int bestMatches = 0;
        for (RecipeEntity recipe : recipes) {
            if (recipe == null || recipe.getIngredients() == null) continue;
            String ingLower = recipe.getIngredients().toLowerCase(Locale.ROOT);
            int matches = 0;
            for (PantryItemEntity pantryItem : expiringSoon) {
                if (pantryItem == null || pantryItem.getName() == null) continue;
                String key = pantryItem.getName().trim().toLowerCase(Locale.ROOT);
                if (!key.isEmpty() && ingLower.contains(key)) {
                    matches++;
                }
            }
            if (matches > bestMatches) {
                bestMatches = matches;
                bestRecipe = recipe;
            }
        }
        return bestRecipe;
    }

    /**
     * Returns makeover dish ideas for common fridge leftovers.
     */
    @NonNull
    public static List<String> suggestLeftoverIdeas(@Nullable String leftoverKey) {
        String key = leftoverKey == null ? "" : leftoverKey.trim().toLowerCase(Locale.ROOT);
        if (key.contains("rice")) {
            return Arrays.asList("Lemon rice", "Veg fried rice", "Curd rice", "Rice pakora");
        }
        if (key.contains("dal")) {
            return Arrays.asList("Dal paratha", "Dal dhokli", "Dal chilla", "Dal dosa");
        }
        if (key.contains("potato") || key.contains("aloo")) {
            return Arrays.asList("Aloo paratha", "Aloo tikki", "Jeera aloo", "Bread roll");
        }
        if (key.contains("roti") || key.contains("chapati")) {
            return Arrays.asList("Kothu roti", "Roti laddoo", "Masala roti strips", "Roti quesadilla");
        }
        if (key.contains("bread")) {
            return Arrays.asList("Bread poha", "Bread upma", "Garlic toast", "Shahi tukda");
        }
        return Collections.singletonList("Tawa pulao or quick masala stir fry");
    }

    /**
     * Records a local purchase timestamp to learn average restock cadence per staple.
     */
    public static void recordPurchaseTimestamp(@NonNull Context context, @NonNull String itemName, long timeMs) {
        String key = itemName.trim().toLowerCase(Locale.ROOT);
        if (key.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_RESTOCK, Context.MODE_PRIVATE);
        String history = prefs.getString(key, "");
        String updated = history.isEmpty() ? String.valueOf(timeMs) : history + "," + timeMs;
        String[] parts = updated.split(",");
        if (parts.length > 6) {
            StringBuilder trimmed = new StringBuilder();
            for (int i = parts.length - 6; i < parts.length; i++) {
                if (trimmed.length() > 0) trimmed.append(',');
                trimmed.append(parts[i]);
            }
            updated = trimmed.toString();
        }
        prefs.edit().putString(key, updated).apply();
    }

    /**
     * Estimates average restock interval in days when at least two purchases are recorded.
     */
    public static int estimateRestockIntervalDays(@NonNull Context context, @NonNull String itemName) {
        String key = itemName.trim().toLowerCase(Locale.ROOT);
        String history = context.getSharedPreferences(PREFS_RESTOCK, Context.MODE_PRIVATE).getString(key, "");
        if (history.isEmpty()) return 0;
        String[] parts = history.split(",");
        if (parts.length < 2) return 0;
        try {
            long first = Long.parseLong(parts[0]);
            long last = Long.parseLong(parts[parts.length - 1]);
            long span = Math.max(0L, last - first);
            return Math.max(1, (int) Math.round((span / (double) (parts.length - 1)) / DAY_MS));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * Returns peak seasonal Indian fruits and vegetables for the given calendar month (1 to 12).
     */
    @NonNull
    public static List<String> getSeasonalProduceForMonth(int month1To12) {
        int m = ((month1To12 - 1) % 12 + 12) % 12 + 1;
        if (m == 11 || m == 12 || m == 1 || m == 2) {
            return Arrays.asList("Methi", "Sarso", "Palak", "Green peas", "Carrot", "Amla", "Cauliflower");
        }
        if (m <= 6) {
            return Arrays.asList("Raw mango", "Bottle gourd", "Cucumber", "Watermelon", "Jamun", "Drumstick");
        }
        return Arrays.asList("Sweet corn", "Bhindi", "Arbi", "Bottle gourd", "Plum", "Pear");
    }
}
