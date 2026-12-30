// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Helpers for RSS/Atom feed parsing, field by field re import diffs,
 * two link recipe merging, link health classification, and batch URL list I/O.
 */
public final class ReimportDiffAndHealthUtil {

    public static final String HEALTH_OK = "OK";
    public static final String HEALTH_REDIRECT = "REDIRECT";
    public static final String HEALTH_RATE_LIMITED = "RATE_LIMITED";
    public static final String HEALTH_BROKEN = "BROKEN";
    public static final String HEALTH_ERROR = "ERROR";

    private ReimportDiffAndHealthUtil() {
    }

    public static final class FeedEntry {
        public final String title;
        public final String url;

        public FeedEntry(String title, String url) {
            this.title = title == null ? "" : title.trim();
            this.url = url == null ? "" : url.trim();
        }
    }

    public static final class FieldDiff {
        public final String fieldName;
        public final String oldValue;
        public final String newValue;

        public FieldDiff(String fieldName, String oldValue, String newValue) {
            this.fieldName = fieldName;
            this.oldValue = oldValue == null ? "" : oldValue.trim();
            this.newValue = newValue == null ? "" : newValue.trim();
        }
    }

    /**
     * Parses RSS 2.0 and Atom feeds into title + link entries without network calls.
     */
    @NonNull
    public static List<FeedEntry> parseRssOrAtomFeed(@Nullable String xml) {
        List<FeedEntry> entries = new ArrayList<>();
        if (xml == null || xml.trim().isEmpty()) {
            return entries;
        }
        try {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(false);
            XmlPullParser parser = factory.newPullParser();
            parser.setInput(new StringReader(xml));

            boolean inEntry = false;
            String currentTag = "";
            String title = "";
            String link = "";
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                String name = parser.getName() == null ? "" : parser.getName().toLowerCase(Locale.ROOT);
                if (event == XmlPullParser.START_TAG) {
                    if ("item".equals(name) || "entry".equals(name)) {
                        inEntry = true;
                        title = "";
                        link = "";
                    } else if (inEntry) {
                        currentTag = name;
                        if ("link".equals(name)) {
                            String href = parser.getAttributeValue(null, "href");
                            if (href != null && !href.trim().isEmpty()) {
                                link = href.trim();
                            }
                        }
                    }
                } else if (event == XmlPullParser.TEXT && inEntry) {
                    String text = parser.getText() == null ? "" : parser.getText().trim();
                    if (!text.isEmpty()) {
                        if ("title".equals(currentTag) && title.isEmpty()) {
                            title = text;
                        } else if ("link".equals(currentTag) && link.isEmpty()) {
                            link = text;
                        }
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    if ("item".equals(name) || "entry".equals(name)) {
                        if (!link.isEmpty()) {
                            entries.add(new FeedEntry(title.isEmpty() ? link : title,
                                    LinkImportEnhancerUtil.stripTrackingParams(link)));
                        }
                        inEntry = false;
                    }
                    currentTag = "";
                }
                event = parser.next();
            }
        } catch (Exception ignored) {
            return entries;
        }
        return entries;
    }

    /**
     * Computes field by field differences between an existing recipe and fresh link data.
     */
    @NonNull
    public static List<FieldDiff> computeFieldDiffs(
            @Nullable RecipeEntity existing,
            @Nullable String newTitle,
            @Nullable String newIngredients,
            @Nullable String newInstructions,
            int newPrepMinutes,
            int newCookMinutes,
            @Nullable String newCalories
    ) {
        List<FieldDiff> diffs = new ArrayList<>();
        if (existing == null) {
            return diffs;
        }
        compareField(diffs, "Title", existing.getName(), newTitle);
        compareField(diffs, "Ingredients", existing.getIngredients(), newIngredients);
        compareField(diffs, "Instructions", existing.getInstructions(), newInstructions);
        if (newPrepMinutes > 0 && newPrepMinutes != existing.getPrepTimeMinutes()) {
            diffs.add(new FieldDiff("Prep time", String.valueOf(existing.getPrepTimeMinutes()), String.valueOf(newPrepMinutes)));
        }
        if (newCookMinutes > 0 && newCookMinutes != existing.getCookTimeMinutes()) {
            diffs.add(new FieldDiff("Cook time", String.valueOf(existing.getCookTimeMinutes()), String.valueOf(newCookMinutes)));
        }
        compareField(diffs, "Calories", existing.getCalories(), newCalories);
        return diffs;
    }

    private static void compareField(List<FieldDiff> out, String label, @Nullable String oldVal, @Nullable String newVal) {
        String o = oldVal == null ? "" : oldVal.trim();
        String n = newVal == null ? "" : newVal.trim();
        if (!n.isEmpty() && !n.equals(o)) {
            out.add(new FieldDiff(label, o, n));
        }
    }

    /**
     * Merges complementary text blocks from two links without duplicating lines.
     */
    @NonNull
    public static String mergeUniqueLines(@Nullable String primary, @Nullable String secondary) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> ordered = new ArrayList<>();
        appendLines(primary, seen, ordered);
        appendLines(secondary, seen, ordered);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordered.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(ordered.get(i));
        }
        return sb.toString();
    }

    private static void appendLines(@Nullable String text, Set<String> seen, List<String> ordered) {
        if (text == null || text.trim().isEmpty()) return;
        for (String line : text.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(key)) {
                ordered.add(trimmed);
            }
        }
    }

    /**
     * Classifies an HTTP status code for manual link health checks.
     */
    @NonNull
    public static String classifyLinkHealth(int httpStatus) {
        if (httpStatus >= 200 && httpStatus < 300) return HEALTH_OK;
        if (httpStatus >= 300 && httpStatus < 400) return HEALTH_REDIRECT;
        if (httpStatus == 429) return HEALTH_RATE_LIMITED;
        if (httpStatus == 404 || httpStatus == 410) return HEALTH_BROKEN;
        return HEALTH_ERROR;
    }

    /**
     * Exports a list of URLs into a clean one URL per line plain text batch.
     */
    @NonNull
    public static String exportBatchLinksText(@Nullable List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return "";
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String u : urls) {
            if (u != null && !u.trim().isEmpty()) {
                unique.add(LinkImportEnhancerUtil.stripTrackingParams(u.trim()));
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String u : unique) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(u);
        }
        return sb.toString();
    }

    /**
     * Parses a plain text batch of URLs (one per line), unwrapping AMP and tracking tags.
     */
    @NonNull
    public static List<String> parseBatchLinksText(@Nullable String rawText) {
        Set<String> out = new LinkedHashSet<>();
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ArrayList<>(out);
        }
        for (String line : rawText.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                out.add(LinkImportEnhancerUtil.stripTrackingParams(LinkImportEnhancerUtil.unwrapAmpUrl(trimmed)));
            }
        }
        return new ArrayList<>(out);
    }
}
