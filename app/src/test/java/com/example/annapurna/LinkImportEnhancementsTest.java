// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class LinkImportEnhancementsTest {

    @Test
    public void testAmpUnwrapAndTrackingStrip() {
        assertEquals(
                "https://example.com/recipes/paneer",
                LinkImportEnhancerUtil.unwrapAmpUrl("https://www.google.com/amp/s/example.com/recipes/paneer")
        );
        assertEquals(
                "https://example.com/dal",
                LinkImportEnhancerUtil.unwrapAmpUrl("https://example-com.cdn.ampproject.org/v/s/example.com/dal")
        );
        assertEquals(
                "https://example.com/pulao?serving=4",
                LinkImportEnhancerUtil.stripTrackingParams(
                        "https://example.com/pulao?serving=4&utm_source=ig&fbclid=xyz&igsh=abc&si=999")
        );
    }

    @Test
    public void testCanonicalExtendedPlatformsAndMediaGuards() {
        String html = "<head><link rel=\"canonical\" href=\"https://chef.example/palak?utm_source=x\"/></head>";
        assertEquals("https://chef.example/palak", LinkImportEnhancerUtil.extractCanonicalLink(html, "https://chef.example/"));
        assertEquals(LinkImportEnhancerUtil.PLATFORM_BLUESKY,
                LinkImportEnhancerUtil.detectExtendedPlatform("https://bsky.app/profile/chef.bsky.social/post/123"));
        assertEquals(LinkImportEnhancerUtil.PLATFORM_NOTION,
                LinkImportEnhancerUtil.detectExtendedPlatform("https://chef.notion.site/Masala-Chai-abc"));
        assertEquals(LinkImportEnhancerUtil.PLATFORM_MASTODON,
                LinkImportEnhancerUtil.detectExtendedPlatform("https://mastodon.social/@chef/10999"));

        assertTrue(LinkImportEnhancerUtil.isDirectMediaOrPdfUrl("https://example.com/card.pdf", null));
        assertTrue(LinkImportEnhancerUtil.isDirectMediaOrPdfUrl("https://example.com/file", "image/jpeg"));
        assertFalse(LinkImportEnhancerUtil.isDirectMediaOrPdfUrl("https://example.com/recipe", "text/html"));
        assertTrue(LinkImportEnhancerUtil.isAcceptableRemoteImageSize(1024, LinkImportEnhancerUtil.DEFAULT_MAX_IMAGE_BYTES));
        assertFalse(LinkImportEnhancerUtil.isAcceptableRemoteImageSize(25L * 1024 * 1024, LinkImportEnhancerUtil.DEFAULT_MAX_IMAGE_BYTES));
        assertTrue(LinkImportEnhancerUtil.isSupportedContentEncoding("gzip"));
        assertFalse(LinkImportEnhancerUtil.isSupportedContentEncoding("br"));
    }

    @Test
    public void testChaptersDomainRulesAndQrPayload() {
        Context ctx = RuntimeEnvironment.getApplication();
        List<String> steps = Arrays.asList("Prep tadka in ghee", "Serve warm");
        List<LinkImportEnhancerUtil.ChapterMarker> chapters = java.util.Collections.singletonList(
                new LinkImportEnhancerUtil.ChapterMarker("tadka", 125));
        List<String> mapped = LinkImportEnhancerUtil.mapYouTubeChaptersToSteps(steps, chapters);
        assertEquals("[2:05] Prep tadka in ghee", mapped.get(0));
        assertEquals("Serve warm", mapped.get(1));

        LinkImportEnhancerUtil.saveDomainCleanupPhrase(ctx, "https://www.myblog.in/dal", "Subscribe for more");
        assertEquals("Subscribe for more", LinkImportEnhancerUtil.loadDomainCleanupPhrase(ctx, "myblog.in"));
        assertEquals("Great dal recipe.",
                LinkImportEnhancerUtil.applyDomainCleanup("Great dal recipe. Subscribe for more recipes!", "Subscribe for more"));
        assertEquals("https://example.com/chai",
                LinkImportEnhancerUtil.extractUrlFromQrPayload("Scan recipe: https://www.google.com/amp/s/example.com/chai?si=1"));
    }

    @Test
    public void testDomHydratedWpPrintRoundupAndCuisine() {
        String wpHtml = "<li class=\"wprm-recipe-ingredient\">2 cups rice</li>"
                + "<div class=\"wprm-recipe-instruction-text\">Rinse and soak rice.</div>";
        RecipeCardDomExtractor.ExtractedCard card = RecipeCardDomExtractor.extractFromWpOrTastyCard(wpHtml);
        assertTrue(card.hasContent());
        assertEquals("2 cups rice", card.ingredients.get(0));
        assertEquals("Rinse and soak rice.", card.instructions.get(0));

        String nextHtml = "<script id=\"__NEXT_DATA__\" type=\"application/json\">"
                + "{\"props\":{\"@type\":\"Recipe\",\"name\":\"Chana Masala\",\"recipeCuisine\":\"Indian\"}}</script>";
        JSONObject hydrated = RecipeCardDomExtractor.extractFromHydratedState(nextHtml);
        assertNotNull(hydrated);
        assertEquals("Chana Masala", hydrated.optString("name"));

        assertEquals("https://blog.example/wp-json/wp/v2/posts?slug=dal-tadka",
                RecipeCardDomExtractor.buildWordPressRestApiUrl("https://blog.example/2026/dal-tadka/"));
        assertEquals("https://blog.example/wprm_print/42",
                RecipeCardDomExtractor.findPrintCardUrl("<a href=\"/wprm_print/42\">Print</a>", "https://blog.example/post"));

        String roundupHtml = "<script type=\"application/ld+json\">"
                + "{\"@type\":\"ItemList\",\"itemListElement\":["
                + "{\"name\":\"Paneer Tikka\",\"url\":\"https://b.com/1\"},"
                + "{\"name\":\"Aloo Gobi\",\"url\":\"https://b.com/2\"}]}</script>";
        List<RecipeCardDomExtractor.RoundupEntry> roundup = RecipeCardDomExtractor.extractRoundupRecipes(roundupHtml);
        assertEquals(2, roundup.size());

        String cuisineHtml = "<script type=\"application/ld+json\">"
                + "{\"@type\":\"Recipe\",\"name\":\"Dosa\",\"recipeCuisine\":\"South Indian\",\"keywords\":\"breakfast, crispy\"}</script>";
        List<String> tags = RecipeCardDomExtractor.extractBreadcrumbAndCuisineTags(cuisineHtml);
        assertTrue(tags.contains("South Indian"));
        assertTrue(tags.contains("breakfast"));
    }

    @Test
    public void testCacheRateLimitAndDomainSummary() {
        Context ctx = RuntimeEnvironment.getApplication();
        String url = "https://cook.example/roti?utm_source=test";
        ImportCacheAndRateLimitStore.storeValidators(ctx, url, "\"abc123\"", "Tue, 29 Dec 2026 10:00:00 GMT");
        assertEquals("\"abc123\"", ImportCacheAndRateLimitStore.getEtag(ctx, "https://cook.example/roti"));
        assertEquals("Tue, 29 Dec 2026 10:00:00 GMT", ImportCacheAndRateLimitStore.getLastModified(ctx, "https://cook.example/roti"));

        long now = 1_000_000L;
        ImportCacheAndRateLimitStore.recordHostBackoff(ctx, url, 30_000L, now);
        assertTrue(ImportCacheAndRateLimitStore.isHostCoolingDown(ctx, "https://www.cook.example/naan", now + 10_000L));
        assertFalse(ImportCacheAndRateLimitStore.isHostCoolingDown(ctx, "https://other.example/naan", now + 10_000L));
        assertFalse(ImportCacheAndRateLimitStore.isHostCoolingDown(ctx, url, now + 40_000L));

        String summary = ImportCacheAndRateLimitStore.formatQueueDomainSummary(Arrays.asList(
                "https://www.a.com/1", "https://a.com/2", "https://b.com/3"));
        assertTrue(summary.contains("a.com: 2"));
        assertTrue(summary.contains("b.com: 1"));
    }

    @Test
    public void testRssDiffMergeHealthAndBatchText() {
        String rss = "<rss><channel><item><title>Khichdi</title><link>https://food.in/khichdi?si=1</link></item></channel></rss>";
        List<ReimportDiffAndHealthUtil.FeedEntry> feed = ReimportDiffAndHealthUtil.parseRssOrAtomFeed(rss);
        assertEquals(1, feed.size());
        assertEquals("Khichdi", feed.get(0).title);
        assertEquals("https://food.in/khichdi", feed.get(0).url);

        RecipeEntity r = new RecipeEntity("Dal", "Mom", "Main Course", "");
        r.setIngredients("1 cup dal");
        r.setPrepTimeMinutes(10);
        List<ReimportDiffAndHealthUtil.FieldDiff> diffs = ReimportDiffAndHealthUtil.computeFieldDiffs(
                r, "Dal Tadka", "1 cup dal\n2 tbsp ghee", "", 15, 20, "300");
        assertTrue(diffs.size() >= 3);

        assertEquals("1 cup dal\nSalt\nGhee",
                ReimportDiffAndHealthUtil.mergeUniqueLines("1 cup dal\nSalt", "salt\nGhee"));
        assertEquals(ReimportDiffAndHealthUtil.HEALTH_OK, ReimportDiffAndHealthUtil.classifyLinkHealth(200));
        assertEquals(ReimportDiffAndHealthUtil.HEALTH_RATE_LIMITED, ReimportDiffAndHealthUtil.classifyLinkHealth(429));
        assertEquals(ReimportDiffAndHealthUtil.HEALTH_BROKEN, ReimportDiffAndHealthUtil.classifyLinkHealth(404));

        String exported = ReimportDiffAndHealthUtil.exportBatchLinksText(Arrays.asList(
                "https://a.com/1?utm_medium=share", "https://a.com/1", "https://b.com/2"));
        List<String> parsed = ReimportDiffAndHealthUtil.parseBatchLinksText(exported);
        assertEquals(2, parsed.size());
    }
}
