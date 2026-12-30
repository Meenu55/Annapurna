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

import java.nio.charset.StandardCharsets;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class LinkImportWave2Test {

    @Test
    public void testWrappersUnicodeHttpsAndThumbnails() {
        assertEquals("https://example.com/dal",
                LinkWrapperAndSanitizerUtil.unwrapRedirectWrapper(
                        "https://www.google.com/url?q=https%3A%2F%2Fexample.com%2Fdal&sa=U"));
        assertEquals("https://food.in/paneer",
                LinkWrapperAndSanitizerUtil.unwrapRedirectWrapper(
                        "https://l.instagram.com/?u=https%3A%2F%2Ffood.in%2Fpaneer&e=AT"));
        assertEquals("https://example.com/chai",
                LinkWrapperAndSanitizerUtil.stripInvisibleUnicode("\u200Bhttps://example.com/chai\uFEFF"));
        assertEquals("https://oldblog.example/dal",
                LinkWrapperAndSanitizerUtil.upgradeHttpToHttpsCandidate("http://oldblog.example/dal"));

        assertFalse(LinkWrapperAndSanitizerUtil.isValidThumbnailUrlOrDataUri("https://cdn.example/1x1.png"));
        assertFalse(LinkWrapperAndSanitizerUtil.isValidThumbnailUrlOrDataUri("data:image/png;base64,iVBOR"));
        assertTrue(LinkWrapperAndSanitizerUtil.isValidThumbnailUrlOrDataUri("https://cdn.example/dish.jpg"));
    }

    @Test
    public void testBookmarksEmailJsonFeedSitemapAndMarkdown() {
        String bookmarks = "<DT><A HREF=\"https://news.example/home\">News</A>"
                + "<DT><A HREF=\"https://cook.example/masala-chai\">Masala Chai Recipe</A>";
        List<LinkWrapperAndSanitizerUtil.DiscoveredLink> bm =
                LinkWrapperAndSanitizerUtil.parseBookmarksHtml(bookmarks);
        assertEquals(1, bm.size());
        assertEquals("Masala Chai Recipe", bm.get(0).title);

        String eml = "Subject: Sunday Dal\nCheck https://dal.example/tadka and https://dal.example/unsubscribe";
        List<LinkWrapperAndSanitizerUtil.DiscoveredLink> em =
                LinkWrapperAndSanitizerUtil.extractFromEmailNewsletter(eml);
        assertEquals(1, em.size());
        assertEquals("Sunday Dal", em.get(0).title);

        String jsonFeed = "{\"items\":[{\"title\":\"Poha\",\"url\":\"https://food.in/poha\"}]}";
        assertEquals(1, LinkWrapperAndSanitizerUtil.parseJsonFeed(jsonFeed).size());

        String sitemap = "<urlset><url><loc>https://food.in/idli</loc></url></urlset>";
        assertEquals("https://food.in/idli", LinkWrapperAndSanitizerUtil.parseSitemapXml(sitemap).get(0));

        String md = "---\ntitle: Jeera Rice\nprepTime: 10\ncookTime: 15\nservings: 4\ntags: [rice, quick]\n---\n"
                + "## Ingredients\n- 1 cup basmati rice\n- 1 tsp cumin\n## Steps\n1. Rinse rice.\n2. Temper cumin.";
        LinkWrapperAndSanitizerUtil.MarkdownRecipe parsed = LinkWrapperAndSanitizerUtil.parseMarkdownRecipe(md);
        assertEquals("Jeera Rice", parsed.title);
        assertEquals(10, parsed.prepMinutes);
        assertEquals(4, parsed.servings);
        assertTrue(parsed.ingredients.contains("basmati rice"));
        assertTrue(parsed.instructions.contains("Temper cumin."));
    }

    @Test
    public void testHowToPdfHeuristicsConflictsPlaylistsAndCues() {
        String howTo = "<script type=\"application/ld+json\">"
                + "{\"@type\":\"HowTo\",\"name\":\"Soft Roti\",\"step\":[{\"text\":\"Knead dough.\"}]}</script>";
        UnstructuredRecipeSignalsUtil.FallbackSchemaResult fb =
                UnstructuredRecipeSignalsUtil.extractFromHowToOrVideoObject(howTo);
        assertTrue(fb.hasContent());
        assertEquals("Soft Roti", fb.title);

        byte[] fakePdf = "BT (2 cups flour) Tj (Bake 20 mins) Tj ET".getBytes(StandardCharsets.ISO_8859_1);
        List<String> pdfLines = UnstructuredRecipeSignalsUtil.extractBasicPdfTextLines(fakePdf);
        assertEquals(2, pdfLines.size());

        String messyHtml = "<p>We went hiking in the mountains last summer with family.</p>"
                + "<li>Heat 2 tbsp ghee and simmer 1 cup dal for 10 mins.</li>";
        List<String> hits = UnstructuredRecipeSignalsUtil.extractKitchenSignalBlocks(messyHtml);
        assertEquals(1, hits.size());

        assertEquals(12, UnstructuredRecipeSignalsUtil.detectServingConflict("Besan Laddoo Makes 12", 4));
        assertTrue(UnstructuredRecipeSignalsUtil.isYouTubePlaylistUrl("https://www.youtube.com/playlist?list=PL123"));
        assertFalse(UnstructuredRecipeSignalsUtil.isYouTubePlaylistUrl("https://www.youtube.com/watch?v=abc&list=PL123"));

        List<String> cues = UnstructuredRecipeSignalsUtil.detectDietAndAllergenCues(
                "Eggless Jain Cake", "no-onion-no-garlic-cake");
        assertTrue(cues.contains("Eggless"));
        assertTrue(cues.contains("Jain"));
        assertTrue(cues.contains("No Onion No Garlic"));

        assertEquals("Part 2", UnstructuredRecipeSignalsUtil.detectSeriesPartInfo("Biryani Masala Part 2"));
        assertEquals("@ranveerbrar", UnstructuredRecipeSignalsUtil.extractCreatorHandle("Recipe by @ranveerbrar"));
        UnstructuredRecipeSignalsUtil.PrepCostSummary pcs =
                UnstructuredRecipeSignalsUtil.extractMealPrepBoxAndCost("$2.50 per bowl, 5 meal prep boxes");
        assertEquals(5, pcs.boxCount);
        assertEquals("$2.50", pcs.costPerServing);
    }

    @Test
    public void testPrivacyScorecardFuzzyDuplicateAndScrubber() {
        Context ctx = RuntimeEnvironment.getApplication();
        ImportPrivacyAndReliabilityUtil.setStrictPrivacyMode(ctx, true);
        assertTrue(ImportPrivacyAndReliabilityUtil.isStrictPrivacyMode(ctx));
        ImportPrivacyAndReliabilityUtil.setWifiOnlyQueueEnabled(ctx, true);
        assertTrue(ImportPrivacyAndReliabilityUtil.isWifiOnlyQueueEnabled(ctx));
        ImportPrivacyAndReliabilityUtil.setClipboardPromptEnabled(ctx, true);
        assertTrue(ImportPrivacyAndReliabilityUtil.isClipboardPromptEnabled(ctx));

        ImportPrivacyAndReliabilityUtil.recordDomainOutcome(ctx, "https://www.blog.in/1", true);
        ImportPrivacyAndReliabilityUtil.recordDomainOutcome(ctx, "https://blog.in/2", false);
        assertTrue(ImportPrivacyAndReliabilityUtil.formatDomainReliabilityScorecard(ctx).contains("blog.in: 1 of 2"));

        RecipeEntity existing = new RecipeEntity("Creamy Shahi Paneer Masala", "Chef", "Main Course", "");
        RecipeEntity dup = ImportPrivacyAndReliabilityUtil.findFuzzyDuplicateRecipe(
                "Shahi Paneer Creamy Masala", java.util.Collections.singletonList(existing));
        assertNotNull(dup);

        String dirty = "<div>Cookie: sid=secret123; email=user@example.com; token=abcd</div>";
        String clean = ImportPrivacyAndReliabilityUtil.anonymizeHtmlFixture(dirty);
        assertFalse(clean.contains("secret123"));
        assertFalse(clean.contains("user@example.com"));
        assertFalse(clean.contains("abcd"));

        WebRecipeParserUtil.ParsedWebRecipe p = new WebRecipeParserUtil.ParsedWebRecipe();
        p.name = "Khichdi";
        p.ingredients = "1 cup rice\n1/2 cup dal";
        p.instructions = "Wash and cook.";
        p.calories = "280";
        String preview = ImportPrivacyAndReliabilityUtil.buildImportPreviewSummary(p);
        assertTrue(preview.contains("Khichdi"));
        assertTrue(preview.contains("280 kcal"));
    }
}
