// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Application;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class RecipeAdapterTest {

    private Context themedContext;

    @Before
    public void setUp() {
        themedContext = new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_Annapurna);
    }

    @Test
    public void diffCallback_detectsVideoSourceChangeWithSamePath() {
        String path = "https://youtu.be/abc123";
        RecipeEntity original = new RecipeEntity("Chai", "Mom", "Beverages", path);
        RecipeEntity updated = new RecipeEntity("Chai", "Mom", "Beverages", path);
        original.setId(42);
        updated.setId(42);
        assertTrue(RecipeAdapter.DIFF_CALLBACK.areContentsTheSame(original, updated));

        updated.setVideoSource(LinkParserUtil.SOURCE_YOUTUBE);

        assertTrue(RecipeAdapter.DIFF_CALLBACK.areItemsTheSame(original, updated));
        assertFalse(RecipeAdapter.DIFF_CALLBACK.areContentsTheSame(original, updated));
    }

    @Test
    public void localizeCategory_handlesLegacyAndCustomNames() {
        assertEquals(themedContext.getString(R.string.cat_sweets),
                RecipeAdapter.localizeCategory(themedContext, "Dessert"));
        assertEquals(themedContext.getString(R.string.cat_beverages),
                RecipeAdapter.localizeCategory(themedContext, "Beverage"));
        assertEquals(themedContext.getString(R.string.cat_general),
                RecipeAdapter.localizeCategory(themedContext, "General"));
        assertEquals("Street Food", RecipeAdapter.localizeCategory(themedContext, "Street Food"));
        assertEquals("", RecipeAdapter.localizeCategory(themedContext, null));
    }

    @Test
    public void localizeDifficulty_handlesKnownAndUnknownValues() {
        assertEquals(themedContext.getString(R.string.diff_easy),
                RecipeAdapter.localizeDifficulty(themedContext, "Easy"));
        assertEquals(themedContext.getString(R.string.diff_medium),
                RecipeAdapter.localizeDifficulty(themedContext, "medium"));
        assertEquals(themedContext.getString(R.string.diff_hard),
                RecipeAdapter.localizeDifficulty(themedContext, "HARD"));
        assertEquals("Expert", RecipeAdapter.localizeDifficulty(themedContext, "Expert"));
        assertEquals("", RecipeAdapter.localizeDifficulty(themedContext, null));
    }

    @Test
    public void bind_separatesCategoryPillAndMetaAndHidesBlankChef() {
        View itemView = LayoutInflater.from(themedContext).inflate(R.layout.item_recipe, null, false);
        RecipeEntity recipe = new RecipeEntity("Kanda Poha", "   ", "Breakfast", "");
        recipe.setPrepTimeMinutes(10);
        recipe.setCookTimeMinutes(10);
        recipe.setDifficulty("Easy");

        new RecipeAdapter.RecipeViewHolder(itemView).bind(recipe, null);

        assertEquals(View.GONE, itemView.findViewById(R.id.txtItemChef).getVisibility());
        assertEquals(View.VISIBLE, itemView.findViewById(R.id.txtItemCategory).getVisibility());
        assertEquals(themedContext.getString(R.string.cat_breakfast),
                ((TextView) itemView.findViewById(R.id.txtItemCategory)).getText().toString());
        assertEquals(View.VISIBLE, itemView.findViewById(R.id.txtItemMeta).getVisibility());
        String meta = ((TextView) itemView.findViewById(R.id.txtItemMeta)).getText().toString();
        assertTrue(meta.contains("20m"));
        assertTrue(meta.contains(themedContext.getString(R.string.diff_easy)));
        assertEquals(View.GONE, itemView.findViewById(R.id.imgThumbPlayOverlay).getVisibility());
    }

    @Test
    public void bind_showsPlayOverlayAndBadgeForYouTubeUrl() {
        View itemView = LayoutInflater.from(themedContext).inflate(R.layout.item_recipe, null, false);
        RecipeEntity recipe = new RecipeEntity("Chai", "Mom", "Beverages", "https://youtu.be/abc123");

        new RecipeAdapter.RecipeViewHolder(itemView).bind(recipe, null);

        assertEquals(View.VISIBLE, itemView.findViewById(R.id.imgThumbPlayOverlay).getVisibility());
        assertEquals(View.VISIBLE, itemView.findViewById(R.id.imgItemVideoBadge).getVisibility());
    }
}
