// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.StringReader;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilities for browser bookmarks.html imports, .eml newsletter link extraction,
 * JSON Feed and sitemap.xml discovery, Markdown/Gist recipe parsing, outbound
 * redirect unwrapping, invisible Unicode stripping, HTTPS upgrades, and
 * tracking pixel thumbnail guards.
 */
public final class LinkWrapperAndSanitizerUtil {

    private static final Pattern ANCHOR_HREF_PATTERN = Pattern.compile(
            "<a[^>]{0,300}?href=[\"'](https?://[^\"'<>]++)[\"'][^>]*+>([^<]*+)</a>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern EMAIL_SUBJECT_PATTERN = Pattern.compile(
            "^Subject:\\s*(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
    );

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(https?://[^\\s<>\"')]+)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern INVISIBLE_CHARS = Pattern.compile(
            "[\\u200B\\u200C\\u200D\\u200E\\u200F\\uFEFF\\u00AD]"
    );

    private static final Pattern RECIPE_HINT_PATTERN = Pattern.compile(
            "recipe|cook|bake|kitchen|food|masala|paneer|curry|biryani|dessert|cake|salad|soup|dal|youtube\\.com|youtu\\.be|instagram\\.com",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TAG_STRIP = Pattern.compile("<[^>]*+>");

    private LinkWrapperAndSanitizerUtil() {
    }

    public static final class DiscoveredLink {
        public final String title;
        public final String url;

        public DiscoveredLink(String title, String url) {
            this.title = title == null ? "" : title.trim();
            this.url = url == null ? "" : url.trim();
        }
    }

    public static final class MarkdownRecipe {
        public String title = "";
        public int prepMinutes = 0;
        public int cookMinutes = 0;
        public int servings = 0;
        public String ingredients = "";
        public String instructions = "";
        public String tags = "";
    }

    /**
     * Removes zero width spaces, BOM, soft hyphens, and RTL marks commonly pasted from chat apps.
     */
    @NonNull
    public static String stripInvisibleUnicode(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        return INVISIBLE_CHARS.matcher(raw).replaceAll("").replace('\u00A0', ' ').trim();
    }

    /**
     * Unwraps outbound redirect warning wrappers such as google.com/url?q=...,
     * l.instagram.com/?u=..., and l.facebook.com/l.php?u=...
     */
    @NonNull
    public static String unwrapRedirectWrapper(@Nullable String rawUrl) {
        String clean = stripInvisibleUnicode(rawUrl);
        if (clean.isEmpty()) {
            return "";
        }
        String lower = clean.toLowerCase(Locale.ROOT);
        String targetParam = null;
        if (lower.contains("google.com/url?") || lower.contains("google.co.in/url?")) {
            targetParam = extractQueryParam(clean, "q");
            if (targetParam.isEmpty()) {
                targetParam = extractQueryParam(clean, "url");
            }
        } else if (lower.contains("l.instagram.com/?") || lower.contains("l.facebook.com/l.php?")) {
            targetParam = extractQueryParam(clean, "u");
        } else if (lower.contains("out.reddit.com/?")) {
            targetParam = extractQueryParam(clean, "url");
        }
        if (targetParam != null && !targetParam.isEmpty()) {
            String decoded = urlDecodeSafe(targetParam);
            if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                return decoded;
            }
        }
        return clean;
    }

    @NonNull
    private static String extractQueryParam(@NonNull String url, @NonNull String key) {
        int q = url.indexOf('?');
        if (q < 0) return "";
        int hash = url.indexOf('#', q);
        String query = hash >= 0 ? url.substring(q + 1, hash) : url.substring(q + 1);
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equalsIgnoreCase(key)) {
                return pair.substring(eq + 1);
            }
        }
        return "";
    }

    @NonNull
    private static String urlDecodeSafe(@NonNull String value) {
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (Exception ignored) {
            return value;
        }
    }

    /**
     * Returns an https:// upgrade candidate when a pasted blog URL uses plain http://.
     */
    @NonNull
    public static String upgradeHttpToHttpsCandidate(@Nullable String rawUrl) {
        String clean = stripInvisibleUnicode(rawUrl);
        if (clean.toLowerCase(Locale.ROOT).startsWith("http://")) {
            return "https://" + clean.substring(7);
        }
        return clean;
    }

    /**
     * Rejects empty data URIs, 1x1 tracking pixels, and spacer images.
     */
    public static boolean isValidThumbnailUrlOrDataUri(@Nullable String url) {
        if (url == null) return false;
        String trimmed = stripInvisibleUnicode(url);
        if (trimmed.isEmpty()) return false;
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("data:")) {
            if (!lower.startsWith("data:image/")) return false;
            int comma = lower.indexOf(',');
            return comma > 0 && trimmed.length() - comma > 180;
        }
        if (lower.contains("1x1") || lower.contains("pixel.") || lower.contains("spacer.")) {
            return false;
        }
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /**
     * Filters exported Chrome/Firefox/Safari bookmarks.html files down to recipe links.
     */
    @NonNull
    public static List<DiscoveredLink> parseBookmarksHtml(@Nullable String html) {
        List<DiscoveredLink> results = new ArrayList<>();
        if (html == null || html.isEmpty()) {
            return results;
        }
        Set<String> seen = new LinkedHashSet<>();
        Matcher m = ANCHOR_HREF_PATTERN.matcher(html);
        while (m.find()) {
            String rawHref = m.group(1);
            String rawLabel = m.group(2);
            if (rawHref == null) continue;
            String url = unwrapRedirectWrapper(rawHref);
            String label = rawLabel != null ? TAG_STRIP.matcher(rawLabel).replaceAll(" ").replaceAll("\\s+", " ").trim() : "";
            String combined = url + " " + label;
            if (RECIPE_HINT_PATTERN.matcher(combined).find() && seen.add(url.toLowerCase(Locale.ROOT))) {
                results.add(new DiscoveredLink(label.isEmpty() ? url : label, url));
            }
        }
        return results;
    }

    /**
     * Extracts subject and unique URLs from forwarded .eml or plain newsletter text.
     */
    @NonNull
    public static List<DiscoveredLink> extractFromEmailNewsletter(@Nullable String rawEml) {
        List<DiscoveredLink> out = new ArrayList<>();
        if (rawEml == null || rawEml.trim().isEmpty()) {
            return out;
        }
        Matcher subj = EMAIL_SUBJECT_PATTERN.matcher(rawEml);
        String subject = "";
        if (subj.find()) {
            String g = subj.group(1);
            if (g != null) subject = g.trim();
        }
        Set<String> seen = new LinkedHashSet<>();
        Matcher um = URL_PATTERN.matcher(stripInvisibleUnicode(rawEml));
        while (um.find()) {
            String url = unwrapRedirectWrapper(um.group(1));
            String lower = url.toLowerCase(Locale.ROOT);
            if (lower.contains("unsubscribe") || lower.contains("tracking") || lower.contains("mailto:")) {
                continue;
            }
            if (seen.add(lower)) {
                out.add(new DiscoveredLink(subject.isEmpty() ? url : subject, url));
            }
        }
        return out;
    }

    /**
     * Parses JSON Feed (application/feed+json) documents into title and URL pairs.
     */
    @NonNull
    public static List<DiscoveredLink> parseJsonFeed(@Nullable String rawJson) {
        List<DiscoveredLink> out = new ArrayList<>();
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return out;
        }
        try {
            JSONObject root = new JSONObject(rawJson.trim());
            JSONArray items = root.optJSONArray("items");
            if (items == null) return out;
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                String url = item.optString("url", "").trim();
                String title = item.optString("title", "").trim();
                if (!url.isEmpty()) {
                    out.add(new DiscoveredLink(title.isEmpty() ? url : title, url));
                }
            }
        } catch (Exception ignored) {
            return out;
        }
        return out;
    }

    /**
     * Extracts recipe candidate URLs from sitemap.xml files.
     */
    @NonNull
    public static List<String> parseSitemapXml(@Nullable String xml) {
        Set<String> out = new LinkedHashSet<>();
        if (xml == null || xml.trim().isEmpty()) {
            return new ArrayList<>(out);
        }
        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(false);
            XmlPullParser parser = factory.newPullParser();
            parser.setInput(new StringReader(xml));
            boolean inLoc = false;
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                String name = parser.getName() == null ? "" : parser.getName().toLowerCase(Locale.ROOT);
                if (event == XmlPullParser.START_TAG && "loc".equals(name)) {
                    inLoc = true;
                } else if (event == XmlPullParser.TEXT && inLoc) {
                    String loc = parser.getText() == null ? "" : parser.getText().trim();
                    if (loc.startsWith("http://") || loc.startsWith("https://")) {
                        out.add(loc);
                    }
                } else if (event == XmlPullParser.END_TAG && "loc".equals(name)) {
                    inLoc = false;
                }
                event = parser.next();
            }
        } catch (Exception ignored) {
            return new ArrayList<>(out);
        }
        return new ArrayList<>(out);
    }

    /**
     * Parses Markdown recipes (such as raw GitHub Gists or Obsidian notes) with optional YAML frontmatter.
     */
    @NonNull
    public static MarkdownRecipe parseMarkdownRecipe(@Nullable String rawMd) {
        MarkdownRecipe recipe = new MarkdownRecipe();
        if (rawMd == null || rawMd.trim().isEmpty()) {
            return recipe;
        }
        String body = rawMd.replace("\r\n", "\n");
        if (body.startsWith("---\n")) {
            int end = body.indexOf("\n---\n", 4);
            if (end > 4) {
                String fm = body.substring(4, end);
                body = body.substring(end + 5);
                for (String line : fm.split("\n")) {
                    int colon = line.indexOf(':');
                    if (colon <= 0) continue;
                    String key = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                    String val = line.substring(colon + 1).trim();
                    if ("title".equals(key)) recipe.title = val;
                    else if ("tags".equals(key)) recipe.tags = val.replace("[", "").replace("]", "").trim();
                    else if ("prep".equals(key) || "preptime".equals(key)) recipe.prepMinutes = parseLeadingInt(val);
                    else if ("cook".equals(key) || "cooktime".equals(key)) recipe.cookMinutes = parseLeadingInt(val);
                    else if ("servings".equals(key)) recipe.servings = parseLeadingInt(val);
                }
            }
        }
        String section = "";
        StringBuilder ing = new StringBuilder();
        StringBuilder steps = new StringBuilder();
        for (String line : body.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("# ") && recipe.title.isEmpty()) {
                recipe.title = trimmed.substring(2).trim();
            } else if (trimmed.startsWith("#")) {
                String heading = trimmed.replaceFirst("^#+\\s*", "").toLowerCase(Locale.ROOT);
                if (heading.contains("ingredient")) section = "ing";
                else if (heading.contains("instruction") || heading.contains("step") || heading.contains("method") || heading.contains("direction")) section = "steps";
                else section = "";
            } else if ("ing".equals(section)) {
                String cleaned = trimmed.replaceFirst("^[-*]\\s*", "");
                if (ing.length() > 0) ing.append('\n');
                ing.append(cleaned);
            } else if ("steps".equals(section)) {
                String cleaned = trimmed.replaceFirst("^(?:\\d+[.)]|[-*])\\s*", "");
                if (steps.length() > 0) steps.append('\n');
                steps.append(cleaned);
            }
        }
        recipe.ingredients = ing.toString();
        recipe.instructions = steps.toString();
        return recipe;
    }

    private static int parseLeadingInt(String raw) {
        Matcher m = Pattern.compile("(\\d+)").matcher(raw);
        if (m.find()) {
            String g = m.group(1);
            if (g == null) return 0;
            try {
                return Integer.parseInt(g);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
