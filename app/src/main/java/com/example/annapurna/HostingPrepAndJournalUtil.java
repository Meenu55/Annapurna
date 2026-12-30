// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Helpers for 5 day tiffin rotation, guest hosting quantity math,
 * mise en place prep stations, sub recipe base gravy links, per recipe
 * taste profile ratings, and offline batch cooking journal notes.
 */
public final class HostingPrepAndJournalUtil {

    private static final String PREFS_BASE_LINKS = "annapurna_base_recipe_links";
    private static final String PREFS_TASTE = "annapurna_taste_profiles";
    private static final String PREFS_JOURNAL = "annapurna_cooking_journal";

    private HostingPrepAndJournalUtil() {
    }

    public static final class GuestMenuQuantities {
        public final int rotis;
        public final double riceCups;
        public final int paneerGrams;
        public final int dalGrams;
        public final int sabziGrams;
        public final double dessertLiters;

        public GuestMenuQuantities(int rotis, double riceCups, int paneerGrams,
                                   int dalGrams, int sabziGrams, double dessertLiters) {
            this.rotis = rotis;
            this.riceCups = riceCups;
            this.paneerGrams = paneerGrams;
            this.dalGrams = dalGrams;
            this.sabziGrams = sabziGrams;
            this.dessertLiters = dessertLiters;
        }
    }

    public static final class TasteProfile {
        public final int spice;
        public final int richness;
        public final int tanginess;
        public final int sweetness;

        public TasteProfile(int spice, int richness, int tanginess, int sweetness) {
            this.spice = clampRating(spice);
            this.richness = clampRating(richness);
            this.tanginess = clampRating(tanginess);
            this.sweetness = clampRating(sweetness);
        }

        private static int clampRating(int v) {
            return Math.max(1, Math.min(5, v));
        }
    }

    /**
     * Picks up to 5 lunchbox dishes minimizing consecutive repeat titles.
     */
    @NonNull
    public static List<RecipeEntity> buildBalancedTiffinRotation(@Nullable List<RecipeEntity> vault) {
        List<RecipeEntity> plan = new ArrayList<>();
        if (vault == null || vault.isEmpty()) {
            return plan;
        }
        Set<Integer> usedIds = new LinkedHashSet<>();
        String lastKey = "";
        for (int day = 0; day < 5; day++) {
            RecipeEntity pick = null;
            for (RecipeEntity candidate : vault) {
                if (candidate == null || usedIds.contains(candidate.getId())) continue;
                String key = primaryWord(candidate.getName());
                if (!key.equals(lastKey)) {
                    pick = candidate;
                    break;
                }
            }
            if (pick == null) {
                for (RecipeEntity candidate : vault) {
                    if (candidate != null && !usedIds.contains(candidate.getId())) {
                        pick = candidate;
                        break;
                    }
                }
            }
            if (pick == null) break;
            usedIds.add(pick.getId());
            lastKey = primaryWord(pick.getName());
            plan.add(pick);
        }
        return plan;
    }

    private static String primaryWord(@Nullable String title) {
        if (title == null) return "";
        String[] parts = title.trim().toLowerCase(Locale.ROOT).split("\\s+");
        return parts.length > 0 ? parts[0] : "";
    }

    /**
     * Calculates balanced Indian party menu quantities for adults and kids.
     */
    @NonNull
    public static GuestMenuQuantities calculateGuestPartyQuantities(int adults, int kids) {
        int safeAdults = Math.max(0, adults);
        int safeKids = Math.max(0, kids);
        double adultEquiv = safeAdults + (safeKids * 0.55);
        int rotis = (int) Math.ceil(adultEquiv * 3.0);
        double riceCups = Math.round(adultEquiv * 0.45 * 2.0) / 2.0;
        int paneerGrams = (int) Math.ceil(adultEquiv * 90.0 / 50.0) * 50;
        int dalGrams = (int) Math.ceil(adultEquiv * 45.0 / 25.0) * 25;
        int sabziGrams = (int) Math.ceil(adultEquiv * 110.0 / 50.0) * 50;
        double dessertLiters = Math.round(adultEquiv * 0.14 * 10.0) / 10.0;
        return new GuestMenuQuantities(rotis, riceCups, paneerGrams, dalGrams, sabziGrams, dessertLiters);
    }

    /**
     * Groups prep and cooking tasks into Wash/Chop, Soak/Grind, and Stove/Cook stations.
     */
    @NonNull
    public static Map<String, List<String>> buildMiseEnPlaceChecklist(
            @Nullable List<String> ingredientLines,
            @Nullable List<String> stepLines
    ) {
        Map<String, List<String>> stations = new LinkedHashMap<>();
        List<String> chop = new ArrayList<>();
        List<String> soakGrind = new ArrayList<>();
        List<String> cook = new ArrayList<>();
        if (ingredientLines != null) {
            for (String line : ingredientLines) {
                if (line == null || line.trim().isEmpty()) continue;
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.contains("chop") || lower.contains("dice") || lower.contains("slice") || lower.contains("grate")) {
                    chop.add(line.trim());
                } else if (lower.contains("soak") || lower.contains("grind") || lower.contains("paste") || lower.contains("blend")) {
                    soakGrind.add(line.trim());
                }
            }
        }
        if (stepLines != null) {
            for (String step : stepLines) {
                if (step == null || step.trim().isEmpty()) continue;
                cook.add(step.trim());
            }
        }
        stations.put("Chop and wash", chop);
        stations.put("Soak and grind", soakGrind);
        stations.put("Stove and finish", cook);
        return stations;
    }

    public static void saveBaseRecipeLink(@NonNull Context context, int mainRecipeId, int baseRecipeId) {
        if (mainRecipeId <= 0 || baseRecipeId <= 0 || mainRecipeId == baseRecipeId) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BASE_LINKS, Context.MODE_PRIVATE);
        Set<String> existing = new LinkedHashSet<>(prefs.getStringSet(String.valueOf(mainRecipeId), new LinkedHashSet<>()));
        existing.add(String.valueOf(baseRecipeId));
        prefs.edit().putStringSet(String.valueOf(mainRecipeId), existing).apply();
    }

    @NonNull
    public static List<Integer> loadBaseRecipeLinks(@NonNull Context context, int mainRecipeId) {
        List<Integer> out = new ArrayList<>();
        if (mainRecipeId <= 0) return out;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_BASE_LINKS, Context.MODE_PRIVATE);
        Set<String> raw = prefs.getStringSet(String.valueOf(mainRecipeId), null);
        if (raw == null) return out;
        for (String idStr : raw) {
            try {
                out.add(Integer.parseInt(idStr));
            } catch (NumberFormatException ignored) {
                // Skip malformed entries.
            }
        }
        return out;
    }

    public static void saveTasteProfile(@NonNull Context context, int recipeId, @NonNull TasteProfile profile) {
        if (recipeId <= 0) return;
        String encoded = profile.spice + "," + profile.richness + "," + profile.tanginess + "," + profile.sweetness;
        context.getSharedPreferences(PREFS_TASTE, Context.MODE_PRIVATE)
                .edit().putString(String.valueOf(recipeId), encoded).apply();
    }

    @NonNull
    public static TasteProfile loadTasteProfile(@NonNull Context context, int recipeId) {
        String encoded = context.getSharedPreferences(PREFS_TASTE, Context.MODE_PRIVATE)
                .getString(String.valueOf(recipeId), "3,3,2,1");
        String[] parts = encoded.split(",");
        if (parts.length == 4) {
            try {
                return new TasteProfile(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3])
                );
            } catch (NumberFormatException ignored) {
                return new TasteProfile(3, 3, 2, 1);
            }
        }
        return new TasteProfile(3, 3, 2, 1);
    }

    public static void addJournalEntry(@NonNull Context context, int recipeId, @NonNull String note, long timeMs) {
        if (recipeId <= 0 || note.trim().isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_JOURNAL, Context.MODE_PRIVATE);
        String prev = prefs.getString(String.valueOf(recipeId), "");
        String cleanNote = note.trim().replace("\n", " ");
        String entry = timeMs + "|" + cleanNote;
        String updated = prev.isEmpty() ? entry : entry + "\n" + prev;
        prefs.edit().putString(String.valueOf(recipeId), updated).apply();
    }

    @NonNull
    public static List<String> loadJournalEntries(@NonNull Context context, int recipeId) {
        List<String> out = new ArrayList<>();
        if (recipeId <= 0) return out;
        String raw = context.getSharedPreferences(PREFS_JOURNAL, Context.MODE_PRIVATE)
                .getString(String.valueOf(recipeId), "");
        if (raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            int sep = line.indexOf('|');
            if (sep > 0 && sep + 1 < line.length()) {
                out.add(line.substring(sep + 1));
            }
        }
        return out;
    }
}
