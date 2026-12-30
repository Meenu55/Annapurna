// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HtmlFixturesAndHelpersTest {

    private String readFixture(String filename) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("fixtures/" + filename)) {
            assertNotNull("Missing fixture: " + filename, in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void parsesHindiJsonLdFixtureWithMicronutrientsAndDiet() throws Exception {
        String html = readFixture("blog_hindi_jsonld.html");
        assertTrue(JsonLdRecipeExtractor.hasJsonLdRecipe(html));
        WebRecipeParserUtil.ParsedWebRecipe parsed = WebRecipeParserUtil.parseHtml(html);
        assertEquals("पनीर बटर मसाला", parsed.name);
        assertEquals("340", parsed.calories);
        assertEquals("4", parsed.fiber);
        assertEquals("520", parsed.sodium);
        assertEquals("Vegetarian", parsed.dietaryTags);
        assertEquals("json_ld", parsed.nutritionSource);
    }

    @Test
    public void parsesYouTubeShortsFixtureWithPinnedCreatorComment() throws Exception {
        String html = readFixture("youtube_shorts_pinned.html");
        WebRecipeParserUtil.ParsedWebRecipe parsed =
                WebRecipeParserUtil.parseYouTubeHtml(html, "dQw4w9WgXcQ");
        assertTrue(parsed.ingredients.contains("paneer"));
        assertEquals("310", parsed.calories);
        assertEquals("22", parsed.protein);
    }

    @Test
    public void detectsLoginWallAndParsesPinterestIndiaFixture() throws Exception {
        assertTrue(SocialHtmlMetaExtractor.looksLikeWallOrBlock(readFixture("login_wall_403.html")));
        String pinHtml = readFixture("pinterest_in.html");
        assertEquals("Crispy Masala Dosa Recipe", SocialHtmlMetaExtractor.extractOgContent(pinHtml, "og:title"));
        WebRecipeParserUtil.ParsedWebRecipe pin = WebRecipeParserUtil.parseHtml(pinHtml);
        assertFalse(pin.name.isEmpty());
        assertTrue(pin.ingredients.contains("rice"));
    }

    @Test
    public void parsesSharedUrlShortcutAndOcrScreenshotText() {
        String urlFile = "[InternetShortcut]\nURL=https://www.youtube.com/watch?v=dQw4w9WgXcQ\n";
        SharedFileImportHelper.SharedFileResult res =
                SharedFileImportHelper.parseRawFileContent(urlFile, "application/octet-stream", "recipe.url");
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", res.extractedUrl);

        String ocr = "High Protein Omelette\nIngredients\n2 Eggs\n1 Onion\nCalories: 240 kcal\nProtein: 16g\nMethod\nWhisk and cook";
        WebRecipeParserUtil.ParsedWebRecipe parsed = OcrImportHelper.toParsedRecipe(ocr);
        assertEquals("High Protein Omelette", parsed.name);
        assertEquals("240", parsed.calories);
        assertEquals("16", parsed.protein);
        assertEquals("ocr_screenshot", parsed.nutritionSource);

        List<BillTextParserUtil.ParsedBillItem> bill =
                OcrImportHelper.toBillItems("Milk 500ml ₹33\nTotal 33");
        assertEquals(1, bill.size());
    }

    @Test
    public void supportsAllSixStarterRecipeLocales() {
        String[] langs = {"en", "hi", "mr", "gu", "ta", "bn"};
        for (String lang : langs) {
            List<RecipeEntity> starters = SampleRecipeSeeder.createStarterRecipes(lang);
            assertEquals("Expected 58 starters for " + lang, 58, starters.size());
            assertFalse(starters.get(0).getName().trim().isEmpty());
            assertFalse(starters.get(0).getCalories().trim().isEmpty());
        }
    }
}
