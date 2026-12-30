// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fallback recipe extractors for WordPress Recipe Maker, Tasty Recipes,
 * Mediavine Create DOM blocks, hydrated SPA JSON blobs (__NEXT_DATA__,
 * __NUXT__, __INITIAL_STATE__), WordPress REST API URLs, print card links,
 * roundup recipe pickers, and breadcrumb/cuisine taxonomy hints.
 */
public final class RecipeCardDomExtractor {

    private static final Pattern WPRM_INGREDIENT = Pattern.compile(
            "class=[\"'][^\"']*wprm-recipe-ingredient[^\"']*[\"'][^>]*>(.*?)</li>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern WPRM_INSTRUCTION = Pattern.compile(
            "class=[\"'][^\"']*wprm-recipe-instruction-text[^\"']*[\"'][^>]*>(.*?)</(?:div|span|p)>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern TASTY_INGREDIENT = Pattern.compile(
            "class=[\"'][^\"']*tasty-recipes-ingredients[^\"']*[\"'][^>]*>(.*?)</ul>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern MV_CREATE_INGREDIENT = Pattern.compile(
            "class=[\"'][^\"']*mv-create-ingredients[^\"']*[\"'][^>]*>(.*?)</ul>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern LIST_ITEM_PATTERN = Pattern.compile(
            "<li[^>]*>(.*?)</li>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern NEXT_DATA_PATTERN = Pattern.compile(
            "<script[^>]*id=[\"']__NEXT_DATA__[\"'][^>]*>(.*?)</script>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern JSON_LD_PATTERN = Pattern.compile(
            "<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern PRINT_LINK_PATTERN = Pattern.compile(
            "href=[\"']([^\"']*(?:wprm_print|/print/?|\\?print=)[^\"']*)[\"']",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TAG_STRIP_PATTERN = Pattern.compile("<[^>]+>");

    private RecipeCardDomExtractor() {
    }

    public static final class ExtractedCard {
        public final String title;
        public final List<String> ingredients;
        public final List<String> instructions;

        public ExtractedCard(String title, List<String> ingredients, List<String> instructions) {
            this.title = title == null ? "" : title.trim();
            this.ingredients = ingredients != null ? ingredients : new ArrayList<>();
            this.instructions = instructions != null ? instructions : new ArrayList<>();
        }

        public boolean hasContent() {
            return !ingredients.isEmpty() || !instructions.isEmpty();
        }
    }

    public static final class RoundupEntry {
        public final String name;
        public final String url;

        public RoundupEntry(String name, String url) {
            this.name = name == null ? "" : name.trim();
            this.url = url == null ? "" : url.trim();
        }
    }

    /**
     * Extracts ingredients and steps from common WordPress recipe card plugins.
     */
    @NonNull
    public static ExtractedCard extractFromWpOrTastyCard(@Nullable String html) {
        if (html == null || html.isEmpty()) {
            return new ExtractedCard("", new ArrayList<>(), new ArrayList<>());
        }
        List<String> ingredients = new ArrayList<>();
        List<String> instructions = new ArrayList<>();

        Matcher wprmIng = WPRM_INGREDIENT.matcher(html);
        while (wprmIng.find()) {
            String cleaned = cleanHtmlText(wprmIng.group(1));
            if (!cleaned.isEmpty()) ingredients.add(cleaned);
        }
        Matcher wprmInst = WPRM_INSTRUCTION.matcher(html);
        while (wprmInst.find()) {
            String cleaned = cleanHtmlText(wprmInst.group(1));
            if (!cleaned.isEmpty()) instructions.add(cleaned);
        }

        if (ingredients.isEmpty()) {
            extractUlItems(TASTY_INGREDIENT.matcher(html), ingredients);
        }
        if (ingredients.isEmpty()) {
            extractUlItems(MV_CREATE_INGREDIENT.matcher(html), ingredients);
        }
        return new ExtractedCard("", ingredients, instructions);
    }

    private static void extractUlItems(Matcher ulMatcher, List<String> out) {
        if (!ulMatcher.find()) return;
        String block = ulMatcher.group(1);
        if (block == null) return;
        Matcher liMatcher = LIST_ITEM_PATTERN.matcher(block);
        while (liMatcher.find()) {
            String cleaned = cleanHtmlText(liMatcher.group(1));
            if (!cleaned.isEmpty()) out.add(cleaned);
        }
    }

    /**
     * Searches hydrated SPA state (__NEXT_DATA__) for a Recipe node when JSON LD is missing.
     */
    @Nullable
    public static JSONObject extractFromHydratedState(@Nullable String html) {
        if (html == null || html.isEmpty()) {
            return null;
        }
        Matcher m = NEXT_DATA_PATTERN.matcher(html);
        if (!m.find()) {
            return null;
        }
        String rawJson = m.group(1);
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject root = new JSONObject(rawJson.trim());
            return findRecipeRecursively(root, 0);
        } catch (Exception ignored) {
            return null;
        }
    }

    @Nullable
    private static JSONObject findRecipeRecursively(@Nullable Object node, int depth) {
        if (node == null || depth > 8) {
            return null;
        }
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            if (JsonLdRecipeExtractor.isRecipeType(obj.opt("@type"))) {
                return obj;
            }
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                JSONObject hit = findRecipeRecursively(obj.opt(k), depth + 1);
                if (hit != null) return hit;
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject hit = findRecipeRecursively(arr.opt(i), depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    /**
     * Builds a WordPress REST API endpoint URL from a standard blog post slug URL.
     */
    @NonNull
    public static String buildWordPressRestApiUrl(@Nullable String postUrl) {
        if (postUrl == null || postUrl.trim().isEmpty()) {
            return "";
        }
        String clean = LinkImportEnhancerUtil.stripTrackingParams(postUrl.trim());
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return "";
        }
        int schemeEnd = clean.indexOf("://") + 3;
        int pathStart = clean.indexOf('/', schemeEnd);
        if (pathStart < 0) {
            return "";
        }
        String origin = clean.substring(0, pathStart);
        String rawPath = clean.substring(pathStart);
        int end = rawPath.length();
        while (end > 0 && rawPath.charAt(end - 1) == '/') {
            end--;
        }
        String trimmedPath = rawPath.substring(0, end);
        int lastSlash = trimmedPath.lastIndexOf('/');
        String slug = lastSlash >= 0 ? trimmedPath.substring(lastSlash + 1) : trimmedPath;
        if (slug.isEmpty() || slug.contains(".") || slug.length() > 120) {
            return "";
        }
        return origin + "/wp-json/wp/v2/posts?slug=" + slug;
    }

    /**
     * Finds a clean print friendly recipe card link inside page HTML.
     */
    @NonNull
    public static String findPrintCardUrl(@Nullable String html, @Nullable String baseUrl) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        Matcher m = PRINT_LINK_PATTERN.matcher(html);
        if (!m.find()) {
            return "";
        }
        String href = m.group(1);
        if (href == null || href.trim().isEmpty()) {
            return "";
        }
        href = href.trim();
        if (href.startsWith("http://") || href.startsWith("https://")) {
            return href;
        }
        if (baseUrl != null && href.startsWith("/")) {
            int schemeEnd = baseUrl.indexOf("://");
            if (schemeEnd > 0) {
                int pathStart = baseUrl.indexOf('/', schemeEnd + 3);
                String origin = pathStart >= 0 ? baseUrl.substring(0, pathStart) : baseUrl;
                return origin + href;
            }
        }
        return "";
    }

    /**
     * Detects multiple recipes in roundup posts (multiple Recipe JSON LD nodes or ItemList entries).
     */
    @NonNull
    public static List<RoundupEntry> extractRoundupRecipes(@Nullable String html) {
        List<RoundupEntry> entries = new ArrayList<>();
        if (html == null || html.isEmpty()) {
            return entries;
        }
        Set<String> seen = new LinkedHashSet<>();
        Matcher m = JSON_LD_PATTERN.matcher(html);
        while (m.find()) {
            String raw = m.group(1);
            if (raw == null) continue;
            try {
                String trimmed = raw.trim();
                if (trimmed.startsWith("{")) {
                    JSONObject obj = new JSONObject(trimmed);
                    collectRoundupNode(obj, entries, seen);
                } else if (trimmed.startsWith("[")) {
                    JSONArray arr = new JSONArray(trimmed);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.optJSONObject(i);
                        if (obj != null) collectRoundupNode(obj, entries, seen);
                    }
                }
            } catch (Exception ignored) {
                // Skip malformed script tags safely.
            }
        }
        return entries;
    }

    private static void collectRoundupNode(JSONObject obj, List<RoundupEntry> entries, Set<String> seen) {
        if (obj.has("@graph")) {
            JSONArray graph = obj.optJSONArray("@graph");
            if (graph != null) {
                for (int i = 0; i < graph.length(); i++) {
                    JSONObject g = graph.optJSONObject(i);
                    if (g != null) collectRoundupNode(g, entries, seen);
                }
            }
        }
        Object typeObj = obj.opt("@type");
        if (JsonLdRecipeExtractor.isRecipeType(typeObj)) {
            String name = obj.optString("name", "").trim();
            String url = obj.optString("url", "").trim();
            String key = (name + "|" + url).toLowerCase(Locale.ROOT);
            if (!name.isEmpty() && seen.add(key)) {
                entries.add(new RoundupEntry(name, url));
            }
        } else if ("ItemList".equalsIgnoreCase(String.valueOf(typeObj))) {
            JSONArray items = obj.optJSONArray("itemListElement");
            if (items != null) {
                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.optJSONObject(i);
                    if (item == null) continue;
                    String name = item.optString("name", "").trim();
                    String url = item.optString("url", "").trim();
                    String key = (name + "|" + url).toLowerCase(Locale.ROOT);
                    if (!url.isEmpty() && seen.add(key)) {
                        entries.add(new RoundupEntry(name.isEmpty() ? url : name, url));
                    }
                }
            }
        }
    }

    /**
     * Extracts cuisine, category, keyword, and breadcrumb tags from JSON LD blocks.
     */
    @NonNull
    public static List<String> extractBreadcrumbAndCuisineTags(@Nullable String html) {
        Set<String> tags = new LinkedHashSet<>();
        if (html == null || html.isEmpty()) {
            return new ArrayList<>(tags);
        }
        Matcher m = JSON_LD_PATTERN.matcher(html);
        while (m.find()) {
            String raw = m.group(1);
            if (raw == null) continue;
            try {
                JSONObject recipe = JsonLdRecipeExtractor.findRecipeNode(raw.trim());
                if (recipe != null) {
                    addStringOrArray(tags, recipe.opt("recipeCuisine"));
                    addStringOrArray(tags, recipe.opt("recipeCategory"));
                    Object kw = recipe.opt("keywords");
                    if (kw instanceof String) {
                        for (String part : ((String) kw).split(",")) {
                            String trimmed = part.trim();
                            if (!trimmed.isEmpty() && trimmed.length() <= 32) tags.add(trimmed);
                        }
                    }
                }
            } catch (Exception ignored) {
                // Skip malformed script tags safely.
            }
        }
        return new ArrayList<>(tags);
    }

    private static void addStringOrArray(Set<String> out, @Nullable Object value) {
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (!s.isEmpty() && s.length() <= 32) out.add(s);
        } else if (value instanceof JSONArray) {
            JSONArray arr = (JSONArray) value;
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "").trim();
                if (!s.isEmpty() && s.length() <= 32) out.add(s);
            }
        }
    }

    @NonNull
    private static String cleanHtmlText(@Nullable String raw) {
        if (raw == null) return "";
        String stripped = TAG_STRIP_PATTERN.matcher(raw).replaceAll(" ");
        return HtmlEntityDecoder.decodeEntities(stripped).replaceAll("\\s+", " ").trim();
    }
}
