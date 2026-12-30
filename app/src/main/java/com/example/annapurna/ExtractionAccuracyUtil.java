// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Focused, linear-time helpers improving recipe link extraction accuracy:
 * Indic digit normalization, nutrition unit/sanity normalization, dozen/yield
 * parsing, roundup/boilerplate/non-cooking-chapter detection, author and image
 * quality selection, title cleaning, dietary validation, and HTML microdata /
 * WordPress recipe card fallbacks.
 */
public final class ExtractionAccuracyUtil {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)");
    private static final Pattern LEADING_DOZEN_PATTERN = Pattern.compile(
            "(?i)\\b(half\\s+a?\\s*dozen|(\\d+)\\s*dozen)\\b");
    private static final Pattern ROUNDUP_TITLE_PATTERN = Pattern.compile(
            "(?i)^(?:top\\s+)?\\d{1,3}\\s+(?:best|easy|quick|healthy|indian|simple|delicious|tasty|amazing|veg|vegetarian|dinner|breakfast|lunch|snack)?\\s*(?:\\w+\\s+){0,2}(?:recipes|ideas|dishes|meals|snacks|desserts)\\b");
    private static final Pattern INSTAGRAM_WRAPPER_PATTERN = Pattern.compile(
            "(?i)^@?[A-Za-z0-9._]{1,35}\\s+on\\s+(?:instagram|tiktok|threads|facebook)\\s*:\\s*[\"\\u201c]?(.+?)[\"\\u201d]?\\s*$");
    private static final Pattern TRAILING_BLOG_NAME_PATTERN = Pattern.compile(
            "^(.*?)\\s*[|\\-\\u2013\\u2014\\u2022\\u00b7]\\s*(?:swasthi'?s\\s+recipes|hebbars?\\s+kitchen|tarla\\s+dalal|archana'?s\\s+kitchen|bbc\\s+good\\s+food|allrecipes|serious\\s+eats|bon\\s+app[eé]tit|food\\s+network|veg\\s+recipes\\s+of\\s+india|dassana'?s\\s+veg\\s+recipes|ranveer\\s+brar|kabita'?s\\s+kitchen|rajshri\\s+food|cook\\s+with\\s+parul|yfl|your\\s+food\\s+lab)\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CLICKBAIT_PREFIX_PATTERN = Pattern.compile(
            "(?i)^(?:watch|viral|must\\s+try|trending|omg|best\\s+ever)\\s*[:!\\-\\u2013\\u2014]?\\s+");
    private static final Pattern CLICKBAIT_SUFFIX_PATTERN = Pattern.compile(
            "(?i)\\s*[|\\-\\u2013\\u2014]\\s*(?:easy\\s*(?:&|and)\\s*tasty|must\\s+try|best\\s+ever|viral\\s+recipe|super\\s+easy)\\s*!*$");
    private static final Pattern INLINE_HASHTAG_PATTERN = Pattern.compile("\\s+#[\\p{L}\\p{N}_]+");
    private static final Pattern NON_VEG_WORD_PATTERN = Pattern.compile(
            "(?i)\\b(?:chicken|mutton|lamb|goat|beef|pork|bacon|ham|sausage|fish|salmon|tuna|prawn|prawns|shrimp|crab|lobster|eggs?|egg\\s+white|egg\\s+yolk)\\b");
    private static final Pattern EGGLESS_CUE_PATTERN = Pattern.compile(
            "(?i)\\b(?:eggless|egg\\s+free|no\\s+egg|without\\s+egg|vegan\\s+egg|flax\\s+egg|chia\\s+egg)\\b");

    private static final Set<String> GENERIC_AUTHORS = new HashSet<>(Arrays.asList(
            "admin", "administrator", "editor", "editorial", "staff", "team",
            "user", "author", "unknown", "wordpress", "guest"
    ));

    private static final Set<String> NON_COOKING_CHAPTER_WORDS = new HashSet<>(Arrays.asList(
            "intro", "introduction", "outro", "welcome", "taste test", "tasting",
            "sponsor", "sponsored", "giveaway", "bloopers", "preview", "conclusion",
            "subscribe", "promo", "announcement", "thumbnail", "end screen",
            "final look", "eating", "mukbang", "review"
    ));

    private static final Set<String> NOISE_IMAGE_MARKERS = new HashSet<>(Arrays.asList(
            "logo", "avatar", "icon", "favicon", "sprite", "blank", "1x1",
            "profile_pic", "pixel", "placeholder", "default_profile", "badge"
    ));

    private ExtractionAccuracyUtil() {
    }

    /** Converts Devanagari, Gujarati, Tamil, and Bengali digits to ASCII 0..9. */
    public static String normalizeIndicDigits(String input) {
        if (input == null || input.isEmpty()) return "";
        StringBuilder out = null;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            char mapped = c;
            if (c >= '\u0966' && c <= '\u096F') {
                mapped = (char) ('0' + (c - '\u0966')); // Devanagari (hi, mr)
            } else if (c >= '\u0AE6' && c <= '\u0AEF') {
                mapped = (char) ('0' + (c - '\u0AE6')); // Gujarati
            } else if (c >= '\u0BE6' && c <= '\u0BEF') {
                mapped = (char) ('0' + (c - '\u0BE6')); // Tamil
            } else if (c >= '\u09E6' && c <= '\u09EF') {
                mapped = (char) ('0' + (c - '\u09E6')); // Bengali
            }
            if (mapped != c) {
                if (out == null) {
                    out = new StringBuilder(input.length());
                    out.append(input, 0, i);
                }
                out.append(mapped);
            } else if (out != null) {
                out.append(c);
            }
        }
        return out != null ? out.toString() : input;
    }

    /** Parses leading serving count, including dozen / half dozen expressions. */
    public static int parseServingCount(String rawYield) {
        if (rawYield == null || rawYield.trim().isEmpty()) return 0;
        String norm = normalizeIndicDigits(rawYield.trim());
        Matcher dm = LEADING_DOZEN_PATTERN.matcher(norm);
        if (dm.find()) {
            if (dm.group(2) != null) {
                try {
                    return Math.max(0, Integer.parseInt(dm.group(2)) * 12);
                } catch (NumberFormatException ignored) {
                }
            }
            return 6;
        }
        Matcher m = Pattern.compile("(\\d+)").matcher(norm);
        if (m.find()) {
            try {
                return Math.max(0, Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    /**
     * Normalizes JSON-LD nutrition values: handles European decimal commas,
     * converts {@code kJ} calories to {@code kcal}, converts {@code sodium}
     * grams to {@code mg}, and drops extreme or negative values.
     */
    public static String normalizeNutritionValue(String fieldKey, String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) return "";
        String norm = normalizeIndicDigits(rawValue.trim());
        String lower = norm.toLowerCase(Locale.ROOT);
        Matcher m = NUMBER_PATTERN.matcher(norm);
        if (!m.find()) return "";
        String numStr = m.group(1);
        // Handle European decimal comma when no period is present (e.g. "2,5 g").
        if (numStr.indexOf(',') >= 0 && numStr.indexOf('.') < 0) {
            int comma = numStr.indexOf(',');
            int afterDigits = numStr.length() - comma - 1;
            if (afterDigits == 1 || afterDigits == 2) {
                numStr = numStr.replace(',', '.');
            } else {
                numStr = numStr.replace(",", "");
            }
        }
        double value;
        try {
            value = Double.parseDouble(numStr);
        } catch (NumberFormatException e) {
            return "";
        }
        if (value <= 0.0) return "";
        String key = fieldKey == null ? "" : fieldKey.toLowerCase(Locale.ROOT);
        if (key.contains("calorie")) {
            if (lower.contains("kj")) value = value / 4.184;
            if (value > 15_000.0) return "";
            return VideoSignalExtractor.formatClean(Math.round(value));
        }
        if (key.contains("sodium")) {
            // Convert grams to milligrams when unit is explicitly "g" (not "mg").
            boolean isGrams = Pattern.compile("\\d\\s*g\\b").matcher(lower).find()
                    && !lower.contains("mg");
            if (isGrams) value *= 1000.0;
            if (value > 50_000.0) return "";
            return VideoSignalExtractor.formatClean(value);
        }
        if (key.contains("servingsize")) {
            // Only keep explicit gram/ml weights; skip "1 bowl", "2 pieces", etc.
            if (!Pattern.compile("\\d\\s*(?:g|gm|grams?|ml)\\b").matcher(lower).find()) {
                return "";
            }
            if (value > 5_000.0) return "";
            return VideoSignalExtractor.formatClean(value);
        }
        if (value > 2_000.0) return "";
        return VideoSignalExtractor.formatClean(value);
    }

    /** True when a nutrition block explicitly reports values per 100g or 100ml. */
    public static boolean isPer100gUnit(String rawText) {
        if (rawText == null || rawText.isEmpty()) return false;
        String lower = rawText.toLowerCase(Locale.ROOT);
        return lower.contains("per 100g") || lower.contains("per 100 g")
                || lower.contains("per 100ml") || lower.contains("per 100 ml")
                || lower.equals("100g") || lower.equals("100 g");
    }

    /** Detects likely implausible creator macros (for example 120 kcal for 1 cup ghee). */
    public static boolean isCredibleMacroTotal(String caloriesRaw, String ingredients) {
        if (caloriesRaw == null || caloriesRaw.trim().isEmpty()
                || ingredients == null || ingredients.trim().isEmpty()) {
            return true;
        }
        double kcal;
        try {
            kcal = Double.parseDouble(caloriesRaw.trim());
        } catch (NumberFormatException e) {
            return true;
        }
        if (kcal <= 0) return true;
        String lower = ingredients.toLowerCase(Locale.ROOT);
        if (kcal < 160 && (lower.contains("1 cup ghee") || lower.contains("1 cup oil")
                || lower.contains("1 cup butter") || lower.contains("200g paneer")
                || lower.contains("250g paneer") || lower.contains("200 g paneer"))) {
            return false;
        }
        return true;
    }

    public static boolean isRoundupTitle(String title) {
        if (title == null || title.trim().isEmpty()) return false;
        return ROUNDUP_TITLE_PATTERN.matcher(title.trim()).find();
    }

    public static boolean isBoilerplateLine(String line) {
        if (line == null || line.trim().isEmpty()) return true;
        String lower = line.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("music:") || lower.startsWith("audio credit")
                || lower.startsWith("shot on") || lower.startsWith("camera:")
                || lower.startsWith("lens:") || lower.startsWith("mic:")
                || lower.startsWith("edited on") || lower.contains("accept cookies")
                || lower.contains("jump to recipe") || lower.contains("pin this recipe")
                || lower.equals("advertisement") || lower.startsWith("print recipe");
    }

    public static boolean isNonCookingChapter(String title) {
        if (title == null || title.trim().isEmpty()) return false;
        String lower = title.trim().toLowerCase(Locale.ROOT);
        for (String marker : NON_COOKING_CHAPTER_WORDS) {
            if (lower.equals(marker) || lower.startsWith(marker + " ")
                    || lower.endsWith(" " + marker)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasPinnedCommentCue(String text) {
        if (text == null || text.isEmpty()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("pinned comment") || lower.contains("recipe in comments")
                || lower.contains("measurements in comment") || lower.contains("full recipe in bio");
    }

    public static String stripInlineHashtags(String line) {
        if (line == null || line.isEmpty()) return "";
        String cleaned = INLINE_HASHTAG_PATTERN.matcher(line).replaceAll("").trim();
        return cleaned.isEmpty() ? line.trim() : cleaned;
    }

    /** Strips social wrappers, known blog suffixes, and clickbait framing from titles. */
    public static String stripTitleFraming(String title) {
        if (title == null || title.trim().isEmpty()) return "";
        String cleaned = title.trim();
        Matcher wrapper = INSTAGRAM_WRAPPER_PATTERN.matcher(cleaned);
        if (wrapper.matches()) {
            cleaned = wrapper.group(1).trim();
        }
        Matcher blog = TRAILING_BLOG_NAME_PATTERN.matcher(cleaned);
        if (blog.matches() && !blog.group(1).trim().isEmpty()) {
            cleaned = blog.group(1).trim();
        }
        cleaned = CLICKBAIT_PREFIX_PATTERN.matcher(cleaned).replaceFirst("").trim();
        cleaned = CLICKBAIT_SUFFIX_PATTERN.matcher(cleaned).replaceFirst("").trim();
        return cleaned;
    }

    public static boolean isUsableAuthor(String author) {
        if (author == null) return false;
        String trimmed = author.trim();
        if (trimmed.isEmpty() || trimmed.length() > 80) return false;
        return !GENERIC_AUTHORS.contains(trimmed.toLowerCase(Locale.ROOT));
    }

    public static boolean isNoiseImageUrl(String url) {
        if (url == null || url.trim().isEmpty()) return true;
        String lower = url.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("data:")) return true;
        for (String marker : NOISE_IMAGE_MARKERS) {
            if (lower.contains(marker)) return true;
        }
        return false;
    }

    /** Selects the widest image candidate URL from an HTML {@code srcset} attribute. */
    public static String pickBestSrcsetUrl(String srcset) {
        if (srcset == null || srcset.trim().isEmpty()) return "";
        String bestUrl = "";
        int bestWidth = -1;
        for (String part : srcset.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            String[] pieces = trimmed.split("\\s+");
            String candidate = pieces[0];
            if (isNoiseImageUrl(candidate)) continue;
            int width = 0;
            if (pieces.length >= 2) {
                String desc = pieces[1].toLowerCase(Locale.ROOT);
                if (desc.endsWith("w")) {
                    try {
                        width = Integer.parseInt(desc.substring(0, desc.length() - 1));
                    } catch (NumberFormatException ignored) {
                    }
                } else if (desc.endsWith("x")) {
                    try {
                        width = Math.round(Float.parseFloat(desc.substring(0, desc.length() - 1)) * 1000);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            if (width > bestWidth || (width == bestWidth && bestUrl.isEmpty())) {
                bestWidth = width;
                bestUrl = candidate;
            }
        }
        return bestUrl;
    }

    /** Picks the highest resolution image URL from a JSON-LD {@code image} field. */
    public static String pickBestJsonLdImageUrl(Object imageObj) {
        if (imageObj == null) return "";
        if (imageObj instanceof String) {
            String s = ((String) imageObj).trim();
            return isNoiseImageUrl(s) ? "" : s;
        }
        if (imageObj instanceof JSONObject) {
            JSONObject obj = (JSONObject) imageObj;
            String url = obj.optString("url", "").trim();
            if (url.isEmpty()) url = obj.optString("contentUrl", "").trim();
            return isNoiseImageUrl(url) ? "" : url;
        }
        if (imageObj instanceof JSONArray) {
            JSONArray arr = (JSONArray) imageObj;
            String bestUrl = "";
            long bestScore = -1;
            for (int i = 0; i < arr.length(); i++) {
                Object elem = arr.opt(i);
                String candidate = "";
                long score = 0;
                if (elem instanceof JSONObject) {
                    JSONObject o = (JSONObject) elem;
                    candidate = o.optString("url", "").trim();
                    if (candidate.isEmpty()) candidate = o.optString("contentUrl", "").trim();
                    long w = Math.max(0, o.optLong("width", 0));
                    long h = Math.max(0, o.optLong("height", 0));
                    score = w * h;
                } else if (elem instanceof String) {
                    candidate = ((String) elem).trim();
                }
                if (candidate.isEmpty() || isNoiseImageUrl(candidate)) continue;
                if (score > bestScore || bestUrl.isEmpty()) {
                    bestScore = score;
                    bestUrl = candidate;
                }
            }
            return bestUrl;
        }
        return "";
    }

    /** Collects all {@code suitableForDiet} tags and prevents false Veg labels on non veg ingredients. */
    public static String collectDietaryTags(JSONObject recipeObj, String ingredients) {
        Set<String> tags = new LinkedHashSet<>();
        if (recipeObj != null) {
            Object raw = recipeObj.opt("suitableForDiet");
            if (raw instanceof JSONArray) {
                JSONArray arr = (JSONArray) raw;
                for (int i = 0; i < arr.length(); i++) {
                    String tag = JsonLdRecipeExtractor.cleanDietTag(arr.optString(i, ""));
                    if (!tag.isEmpty()) tags.add(tag);
                }
            } else if (raw instanceof String) {
                String tag = JsonLdRecipeExtractor.cleanDietTag((String) raw);
                if (!tag.isEmpty()) tags.add(tag);
            }
        }
        if (ingredients != null && !ingredients.isEmpty()) {
            boolean hasEggless = EGGLESS_CUE_PATTERN.matcher(ingredients).find();
            boolean hasNonVeg = NON_VEG_WORD_PATTERN.matcher(ingredients).find();
            if (hasNonVeg && !hasEggless) {
                tags.removeIf(t -> t.equalsIgnoreCase("Vegetarian") || t.equalsIgnoreCase("Vegan"));
            }
        }
        return String.join(", ", tags);
    }

    /** Scores parsed recipe completeness to choose the richest JSON-LD node on a page. */
    public static int scoreRecipeCompleteness(WebRecipeParserUtil.ParsedWebRecipe r) {
        if (r == null) return 0;
        int score = 0;
        if (!r.name.isEmpty()) score += 10;
        if (!r.ingredients.isEmpty()) score += Math.min(40, r.ingredients.length() / 10 + 15);
        if (!r.instructions.isEmpty()) score += Math.min(40, r.instructions.length() / 15 + 15);
        if (!r.calories.isEmpty()) score += 15;
        if (r.prepTimeMinutes > 0) score += 5;
        if (r.cookTimeMinutes > 0) score += 5;
        if (!r.thumbnailUrl.isEmpty()) score += 5;
        return score;
    }

    /** Linear-time fallback extractor for Schema.org microdata and WPRM/Tasty/Mediavine cards. */
    public static WebRecipeParserUtil.ParsedWebRecipe extractMicrodataOrCardRecipe(String html) {
        WebRecipeParserUtil.ParsedWebRecipe out = new WebRecipeParserUtil.ParsedWebRecipe();
        if (html == null || html.isEmpty()) return out;

        List<String> ing = extractElementTextsByMarker(html, "itemprop=\"recipeIngredient\"");
        if (ing.isEmpty()) ing = extractElementTextsByMarker(html, "itemprop='recipeIngredient'");
        if (ing.isEmpty()) ing = extractElementTextsByMarker(html, "wprm-recipe-ingredient\"");
        if (ing.isEmpty()) ing = extractElementTextsByMarker(html, "tasty-recipes-ingredients");
        if (ing.isEmpty()) ing = extractElementTextsByMarker(html, "mv-create-ingredients");

        List<String> steps = extractElementTextsByMarker(html, "itemprop=\"recipeInstructions\"");
        if (steps.isEmpty()) steps = extractElementTextsByMarker(html, "itemprop='recipeInstructions'");
        if (steps.isEmpty()) steps = extractElementTextsByMarker(html, "wprm-recipe-instruction-text");
        if (steps.isEmpty()) steps = extractElementTextsByMarker(html, "tasty-recipes-instructions");
        if (steps.isEmpty()) steps = extractElementTextsByMarker(html, "mv-create-instructions");

        if (!ing.isEmpty()) {
            out.ingredients = String.join("\n", ing);
        }
        if (!steps.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            int n = 1;
            for (String s : steps) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(n++).append(". ").append(s);
            }
            out.instructions = sb.toString();
        }
        out.hasRichDetails = !out.ingredients.isEmpty() || !out.instructions.isEmpty();
        return out;
    }

    private static List<String> extractElementTextsByMarker(String html, String marker) {
        List<String> out = new ArrayList<>();
        String lower = html.toLowerCase(Locale.ROOT);
        String needle = marker.toLowerCase(Locale.ROOT);
        int from = 0;
        while (from < lower.length() && out.size() < 80) {
            int hit = lower.indexOf(needle, from);
            if (hit < 0) break;
            int gt = html.indexOf('>', hit);
            if (gt < 0) break;
            int close = html.indexOf("</", gt + 1);
            if (close < 0) break;
            String raw = html.substring(gt + 1, Math.min(close, gt + 800));
            String stripped = stripHtmlTags(raw).trim();
            if (!stripped.isEmpty()) {
                out.add(stripped);
            }
            from = close + 2;
        }
        return out;
    }

    static String stripHtmlTags(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(raw.length());
        boolean inTag = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '<') {
                inTag = true;
            } else if (c == '>') {
                inTag = false;
                sb.append(' ');
            } else if (!inTag) {
                sb.append(c);
            }
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    /** Cross checks extracted calories against Atwater macro energy (4C + 4P + 9F). */
    public static SmartPantryAndNutritionBrainUtil.AtwaterAudit checkAtwaterConsistency(
            double statedCalories, double proteinG, double carbsG, double fatG) {
        return SmartPantryAndNutritionBrainUtil.auditAtwaterEnergy(
                statedCalories, proteinG, carbsG, fatG);
    }
}
