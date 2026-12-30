// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Signal extractors for Schema.org HowTo/VideoObject fallbacks, lightweight
 * literal PDF text extraction, unstructured kitchen density scoring, serving
 * count conflicts, YouTube playlists, diet/allergen slug cues, multi part
 * series notices, creator @handles, and meal prep box/cost captions.
 */
public final class UnstructuredRecipeSignalsUtil {

    private static final int MAX_PDF_BYTES = 4 * 1024 * 1024;

    private static final Pattern JSON_LD_PATTERN = Pattern.compile(
            "<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern PDF_TJ_PATTERN = Pattern.compile("\\(([^()\\\\]{2,180})\\)\\s*Tj");

    private static final Pattern PARAGRAPH_PATTERN = Pattern.compile(
            "<(?:p|li)[^>]*>(.*?)</(?:p|li)>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern KITCHEN_UNIT_PATTERN = Pattern.compile(
            "\\b(?:\\d+\\s*/\\s*\\d+|\\d+(?:\\.\\d+)?)\\s*(?:cups?|tbsp|tsp|grams?|g|kg|ml|oz|lb|katori|chammach|pinch|cloves?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern KITCHEN_VERB_PATTERN = Pattern.compile(
            "\\b(?:heat|boil|simmer|saute|mix|stir|bake|roast|fry|blend|chop|whisk|serve|add|pour|cook|knead)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern YIELD_PATTERN = Pattern.compile(
            "\\b(?:makes|yields?|serves?)\\s+(\\d{1,3})\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SERIES_PATTERN = Pattern.compile(
            "\\b(?:part|ep|episode|day)\\s*#?\\s*(\\d{1,3})\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern HANDLE_PATTERN = Pattern.compile("@([A-Za-z0-9._]{2,30})");

    private static final Pattern BOX_COUNT_PATTERN = Pattern.compile(
            "\\b(\\d{1,2})\\s*(?:meal\\s*prep\\s*)?(?:boxes|containers|bowls|jars)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern COST_PER_SERVING_PATTERN = Pattern.compile(
            "([$₹€£]\\s?\\d+(?:\\.\\d{1,2})?)\\s*(?:per|/)\\s*(?:bowl|serving|meal|box|portion)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TAG_STRIP = Pattern.compile("<[^>]+>");

    private UnstructuredRecipeSignalsUtil() {
    }

    public static final class FallbackSchemaResult {
        public String title = "";
        public String thumbnailUrl = "";
        public String steps = "";
        public String description = "";

        public boolean hasContent() {
            return !title.isEmpty() || !steps.isEmpty();
        }
    }

    public static final class PrepCostSummary {
        public final int boxCount;
        public final String costPerServing;

        public PrepCostSummary(int boxCount, String costPerServing) {
            this.boxCount = boxCount;
            this.costPerServing = costPerServing == null ? "" : costPerServing.trim();
        }
    }

    /**
     * Falls back to Schema.org HowTo (HowToStep) or VideoObject nodes when Recipe is absent.
     */
    @NonNull
    public static FallbackSchemaResult extractFromHowToOrVideoObject(@Nullable String html) {
        FallbackSchemaResult result = new FallbackSchemaResult();
        if (html == null || html.isEmpty()) {
            return result;
        }
        Matcher m = JSON_LD_PATTERN.matcher(html);
        while (m.find()) {
            String raw = m.group(1);
            if (raw == null) continue;
            try {
                JSONObject obj = new JSONObject(raw.trim());
                String type = obj.optString("@type", "");
                if ("HowTo".equalsIgnoreCase(type)) {
                    if (result.title.isEmpty()) result.title = obj.optString("name", "").trim();
                    JSONArray arr = obj.optJSONArray("step");
                    if (arr != null && result.steps.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject s = arr.optJSONObject(i);
                            String text = s != null ? s.optString("text", s.optString("name", "")).trim() : arr.optString(i, "").trim();
                            if (!text.isEmpty()) {
                                if (sb.length() > 0) sb.append('\n');
                                sb.append(text);
                            }
                        }
                        result.steps = sb.toString();
                    }
                } else if ("VideoObject".equalsIgnoreCase(type)) {
                    if (result.title.isEmpty()) result.title = obj.optString("name", "").trim();
                    if (result.description.isEmpty()) result.description = obj.optString("description", "").trim();
                    if (result.thumbnailUrl.isEmpty()) result.thumbnailUrl = obj.optString("thumbnailUrl", "").trim();
                }
            } catch (Exception ignored) {
                // Skip malformed script tags safely.
            }
        }
        return result;
    }

    /**
     * Zero dependency extractor for uncompressed literal PDF text tokens (bounded to 4 MB).
     */
    @NonNull
    public static List<String> extractBasicPdfTextLines(@Nullable byte[] pdfBytes) {
        List<String> lines = new ArrayList<>();
        if (pdfBytes == null || pdfBytes.length == 0 || pdfBytes.length > MAX_PDF_BYTES) {
            return lines;
        }
        String ascii = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        Matcher m = PDF_TJ_PATTERN.matcher(ascii);
        while (m.find()) {
            String token = m.group(1);
            if (token != null) {
                String cleaned = token.replaceAll("\\s+", " ").trim();
                if (cleaned.length() >= 2) {
                    lines.add(cleaned);
                }
            }
        }
        return lines;
    }

    /**
     * Scores HTML paragraphs and list items by kitchen unit and verb density to isolate recipe text.
     */
    @NonNull
    public static List<String> extractKitchenSignalBlocks(@Nullable String html) {
        List<String> scored = new ArrayList<>();
        if (html == null || html.isEmpty()) {
            return scored;
        }
        Matcher m = PARAGRAPH_PATTERN.matcher(html);
        while (m.find()) {
            String raw = m.group(1);
            if (raw == null) continue;
            String text = HtmlEntityDecoder.decodeEntities(TAG_STRIP.matcher(raw).replaceAll(" "))
                    .replaceAll("\\s+", " ").trim();
            if (text.length() < 8 || text.length() > 320) continue;
            int score = 0;
            if (KITCHEN_UNIT_PATTERN.matcher(text).find()) score += 2;
            if (KITCHEN_VERB_PATTERN.matcher(text).find()) score += 1;
            if (score >= 2) {
                scored.add(text);
            }
        }
        return scored;
    }

    /**
     * Detects serving count mismatch between title/notes ("Makes 12 laddoos") and declared servings.
     */
    public static int detectServingConflict(@Nullable String titleOrNotes, int declaredServings) {
        if (titleOrNotes == null || titleOrNotes.trim().isEmpty()) {
            return 0;
        }
        Matcher m = YIELD_PATTERN.matcher(titleOrNotes);
        if (m.find()) {
            String g = m.group(1);
            if (g == null) return 0;
            try {
                int detected = Integer.parseInt(g);
                if (detected > 0 && declaredServings > 0 && detected != declaredServings) {
                    return detected;
                }
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    /**
     * Identifies YouTube playlist URLs that do not point directly to a single watch video.
     */
    public static boolean isYouTubePlaylistUrl(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        String lower = rawUrl.trim().toLowerCase(Locale.ROOT);
        if (!lower.contains("youtube.com") && !lower.contains("youtu.be")) {
            return false;
        }
        return lower.contains("/playlist?") || (lower.contains("list=") && !lower.contains("v=") && !lower.contains("youtu.be/"));
    }

    /**
     * Extracts dietary and allergen cue tags directly from recipe titles or URL slugs.
     */
    @NonNull
    public static List<String> detectDietAndAllergenCues(@Nullable String title, @Nullable String urlSlug) {
        Set<String> tags = new LinkedHashSet<>();
        String combined = ((title == null ? "" : title) + " " + (urlSlug == null ? "" : urlSlug))
                .toLowerCase(Locale.ROOT)
                .replace('-', ' ');
        if (combined.contains("eggless")) tags.add("Eggless");
        if (combined.contains("jain")) tags.add("Jain");
        if (combined.contains("satvik") || combined.contains("sattvik")) tags.add("Satvik");
        if (combined.contains("vegan")) tags.add("Vegan");
        if (combined.contains("gluten free")) tags.add("Gluten Free");
        if (combined.contains("keto")) tags.add("Keto");
        if (combined.contains("no onion no garlic")) tags.add("No Onion No Garlic");
        return new ArrayList<>(tags);
    }

    /**
     * Detects multi part creator series numbering ("Part 1", "Ep 2", "Day 3").
     */
    @NonNull
    public static String detectSeriesPartInfo(@Nullable String title) {
        if (title == null || title.trim().isEmpty()) return "";
        Matcher m = SERIES_PATTERN.matcher(title);
        if (m.find()) {
            String hit = m.group(0);
            return hit != null ? hit.trim() : "";
        }
        return "";
    }

    /**
     * Extracts creator @handle attribution separately from the editable dish title.
     */
    @NonNull
    public static String extractCreatorHandle(@Nullable String text) {
        if (text == null || text.trim().isEmpty()) return "";
        Matcher m = HANDLE_PATTERN.matcher(text);
        if (m.find()) {
            return "@" + m.group(1);
        }
        return "";
    }

    /**
     * Extracts meal prep box counts and per bowl cost hints from fitness reel captions.
     */
    @NonNull
    public static PrepCostSummary extractMealPrepBoxAndCost(@Nullable String text) {
        if (text == null || text.trim().isEmpty()) {
            return new PrepCostSummary(0, "");
        }
        int boxes = 0;
        Matcher bm = BOX_COUNT_PATTERN.matcher(text);
        if (bm.find()) {
            String g = bm.group(1);
            if (g != null) {
                try {
                    boxes = Integer.parseInt(g);
                } catch (NumberFormatException ignored) {
                    // Leave boxes at 0 on malformed numeric match.
                }
            }
        }
        String cost = "";
        Matcher cm = COST_PER_SERVING_PATTERN.matcher(text);
        if (cm.find() && cm.group(1) != null) {
            cost = cm.group(1).trim();
        }
        return new PrepCostSummary(boxes, cost);
    }
}
