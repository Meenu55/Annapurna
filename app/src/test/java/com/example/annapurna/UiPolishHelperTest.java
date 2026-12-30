// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class UiPolishHelperTest {

    @Test
    public void testHeaderCollapseHysteresis() {
        assertFalse(UiPolishHelper.shouldCollapseHeader(5, false));
        assertTrue(UiPolishHelper.shouldCollapseHeader(24, false));
        assertTrue(UiPolishHelper.shouldCollapseHeader(-4, true));
        assertFalse(UiPolishHelper.shouldCollapseHeader(-18, true));
    }

    @Test
    public void testFilterBadgeAndChipCounts() {
        Context ctx = RuntimeEnvironment.getApplication();
        assertEquals("", UiPolishHelper.formatActiveFilterBadge(ctx, 0));
        assertEquals("1 filter active", UiPolishHelper.formatActiveFilterBadge(ctx, 1));
        assertEquals("3 filters active", UiPolishHelper.formatActiveFilterBadge(ctx, 3));
        assertEquals("Favorites", UiPolishHelper.formatChipLabelWithCount("Favorites", 0));
        assertEquals("Favorites (12)", UiPolishHelper.formatChipLabelWithCount("Favorites", 12));
        assertEquals("4 of 9 gathered", UiPolishHelper.formatChecklistProgress(ctx, 4, 9));
    }

    @Test
    public void testTimerAndTempHighlighting() {
        CharSequence result = UiPolishHelper.highlightTimersAndTemps(
                "Bake at 200 C for 25 mins after 3 whistles.", Color.RED);
        assertTrue(result instanceof Spanned);
        BackgroundColorSpan[] spans = ((Spanned) result).getSpans(
                0, result.length(), BackgroundColorSpan.class);
        assertTrue(spans.length >= 2);
    }

    @Test
    public void testIngredientGroupHeadings() {
        assertTrue(UiPolishHelper.isIngredientGroupHeading("For the dough:"));
        assertTrue(UiPolishHelper.isIngredientGroupHeading("For the tadka"));
        assertTrue(UiPolishHelper.isIngredientGroupHeading("Marinade:"));
        assertFalse(UiPolishHelper.isIngredientGroupHeading("2 cups basmati rice washed and soaked"));
        assertEquals("For the dough", UiPolishHelper.formatIngredientGroupHeader("For the dough:"));
    }

    @Test
    public void testSourceBadgesAndStepPreviewAndLines() {
        assertEquals("YouTube", UiPolishHelper.formatSourceBadgeLabel("youtube", ""));
        assertEquals("Instagram", UiPolishHelper.formatSourceBadgeLabel("", "https://www.instagram.com/reel/abc"));
        assertEquals("Web", UiPolishHelper.formatSourceBadgeLabel("", "https://example.com/dal"));
        assertEquals("Manual", UiPolishHelper.formatSourceBadgeLabel("", ""));

        String longStep = "Heat ghee in a heavy bottom pan over medium flame and saute onions until deeply golden brown and fragrant.";
        String preview = UiPolishHelper.buildNextStepPreview(longStep);
        assertTrue(preview.length() <= 72);
        assertTrue(preview.endsWith("..."));

        assertEquals(3, UiPolishHelper.countNonEmptyLines("Salt\n\nPepper\nGhee\n"));
        assertTrue(UiPolishHelper.isValidHttpUrl("https://youtube.com/watch?v=12345"));
        assertFalse(UiPolishHelper.isValidHttpUrl("not a link"));
    }

    @Test
    public void testDashedDrawableDotsAndImportStages() {
        Context ctx = RuntimeEnvironment.getApplication();
        GradientDrawable d = UiPolishHelper.createDashedCardDrawable(Color.GRAY, Color.WHITE, 16f, 2f);
        assertNotNull(d);
        assertEquals("", UiPolishHelper.formatDayFillDots(0));
        assertEquals("•••", UiPolishHelper.formatDayFillDots(3));
        assertEquals("••••", UiPolishHelper.formatDayFillDots(9));
        assertFalse(UiPolishHelper.formatImportStageLabel(ctx, 1).isEmpty());
        assertFalse(UiPolishHelper.formatImportStageLabel(ctx, 2).isEmpty());
        assertFalse(UiPolishHelper.formatImportStageLabel(ctx, 3).isEmpty());
    }
}
