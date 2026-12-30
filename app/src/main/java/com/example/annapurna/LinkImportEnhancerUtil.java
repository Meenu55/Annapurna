// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure utilities for AMP unwrapping, canonical URL extraction, tracking
 * parameter stripping, extended social host detection, media routing,
 * chapter timestamp mapping, per domain cleanup rules, and QR payload URL parsing.
 */
public final class LinkImportEnhancerUtil {

    public static final String PLATFORM_BLUESKY = "BLUESKY";
    public static final String PLATFORM_MASTODON = "MASTODON";
    public static final String PLATFORM_NOTION = "NOTION";
    public static final long DEFAULT_MAX_IMAGE_BYTES = 12L * 1024L * 1024L;

    private static final String PREFS_DOMAIN_RULES = "annapurna_domain_cleanup_rules";

    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "igsh", "igshid", "si", "feature", "fbclid", "mibextid",
            "mc_cid", "mc_eid", "rdt", "spm", "s", "ref_src", "ref_url",
            "amp", "gclid", "dclid", "msclkid", "yclid", "_hsenc", "_hsmi"
    ));

    private static final Pattern CANONICAL_TAG_PATTERN = Pattern.compile(
            "<link[^>]+rel=[\"']canonical[\"'][^>]+href=[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern CANONICAL_TAG_REVERSED_PATTERN = Pattern.compile(
            "<link[^>]+href=[\"']([^\"']+)[\"'][^>]+rel=[\"']canonical[\"']",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern URL_IN_TEXT_PATTERN = Pattern.compile(
            "(https?://[^\\s<>\"')]+)",
            Pattern.CASE_INSENSITIVE
    );

    private LinkImportEnhancerUtil() {
    }

    public static final class ChapterMarker {
        public final String title;
        public final int seconds;

        public ChapterMarker(String title, int seconds) {
            this.title = title == null ? "" : title.trim();
            this.seconds = Math.max(0, seconds);
        }
    }

    /**
     * Unwraps Google AMP cache and viewer URLs back to their canonical publisher URL.
     */
    @NonNull
    public static String unwrapAmpUrl(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "";
        }
        String url = rawUrl.trim();
        String lower = url.toLowerCase(Locale.ROOT);

        // https://www.google.com/amp/s/example.com/recipe
        int googleAmpIdx = lower.indexOf(".google.com/amp/s/");
        if (googleAmpIdx >= 0) {
            return "https://" + url.substring(googleAmpIdx + ".google.com/amp/s/".length());
        }
        int googleAmpPlainIdx = lower.indexOf(".google.com/amp/");
        if (googleAmpPlainIdx >= 0) {
            String rest = url.substring(googleAmpPlainIdx + ".google.com/amp/".length());
            return rest.startsWith("http") ? rest : "https://" + rest;
        }
        // https://example-com.cdn.ampproject.org/v/s/example.com/recipe
        int cdnIdx = lower.indexOf(".cdn.ampproject.org/v/s/");
        if (cdnIdx >= 0) {
            String rest = url.substring(cdnIdx + ".cdn.ampproject.org/v/s/".length());
            return stripAmpQuery(rest.startsWith("http") ? rest : "https://" + rest);
        }
        int cdnPlainIdx = lower.indexOf(".cdn.ampproject.org/c/s/");
        if (cdnPlainIdx >= 0) {
            String rest = url.substring(cdnPlainIdx + ".cdn.ampproject.org/c/s/".length());
            return stripAmpQuery(rest.startsWith("http") ? rest : "https://" + rest);
        }
        return stripAmpQuery(url);
    }

    @NonNull
    private static String stripAmpQuery(@NonNull String url) {
        final String stripped = url.replaceAll("([?&])amp=1(&|$)", "$1")
                .replaceAll("\\?$", "")
                .replaceAll("&$", "")
                .replace("?&", "?");
        if (stripped.endsWith("/amp/")) {
            return stripped.substring(0, stripped.length() - 4);
        }
        if (stripped.endsWith("/amp")) {
            return stripped.substring(0, stripped.length() - 4);
        }
        return stripped;
    }

    /**
     * Removes mobile share and campaign tracking query parameters for reliable deduplication.
     */
    @NonNull
    public static String stripTrackingParams(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "";
        }
        String trimmed = rawUrl.trim();
        int qIdx = trimmed.indexOf('?');
        if (qIdx < 0) {
            return trimmed;
        }
        int hashIdx = trimmed.indexOf('#', qIdx);
        String base = trimmed.substring(0, qIdx);
        String query = hashIdx >= 0 ? trimmed.substring(qIdx + 1, hashIdx) : trimmed.substring(qIdx + 1);
        String fragment = hashIdx >= 0 ? trimmed.substring(hashIdx) : "";

        List<String> kept = new ArrayList<>();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String key = (eq >= 0 ? pair.substring(0, eq) : pair).toLowerCase(Locale.ROOT);
            if (key.startsWith("utm_") || TRACKING_PARAMS.contains(key)) {
                continue;
            }
            kept.add(pair);
        }
        if (kept.isEmpty()) {
            return base + fragment;
        }
        StringBuilder sb = new StringBuilder(base).append('?');
        for (int i = 0; i < kept.size(); i++) {
            if (i > 0) sb.append('&');
            sb.append(kept.get(i));
        }
        sb.append(fragment);
        return sb.toString();
    }

    /**
     * Extracts canonical URL declared via {@code <link rel="canonical">}.
     */
    @NonNull
    public static String extractCanonicalLink(@Nullable String html, @Nullable String baseUrl) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        Matcher m = CANONICAL_TAG_PATTERN.matcher(html);
        String found = m.find() ? m.group(1) : null;
        if (found == null) {
            Matcher mRev = CANONICAL_TAG_REVERSED_PATTERN.matcher(html);
            if (mRev.find()) {
                found = mRev.group(1);
            }
        }
        if (found == null || found.trim().isEmpty()) {
            return "";
        }
        String href = found.trim();
        if (href.startsWith("http://") || href.startsWith("https://")) {
            return stripTrackingParams(href);
        }
        if (baseUrl != null && href.startsWith("/")) {
            try {
                Uri base = Uri.parse(baseUrl);
                if (base.getScheme() != null && base.getHost() != null) {
                    return base.getScheme() + "://" + base.getHost() + href;
                }
            } catch (Exception ignored) {
                return "";
            }
        }
        return "";
    }

    /**
     * Detects additional modern platforms: Bluesky, Mastodon, and Notion public pages.
     */
    @NonNull
    public static String detectExtendedPlatform(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return "";
        }
        String lower = rawUrl.trim().toLowerCase(Locale.ROOT);
        if (lower.contains("bsky.app/profile/")) {
            return PLATFORM_BLUESKY;
        }
        if (lower.contains("notion.site/") || lower.contains("notion.so/")) {
            return PLATFORM_NOTION;
        }
        if (lower.matches(".*https?://[^/]+/@[^/]+/\\d+.*")
                || lower.contains("mastodon.social/@")) {
            return PLATFORM_MASTODON;
        }
        return "";
    }

    /**
     * Identifies direct PDF or image URLs so callers route to OCR or thumbnail preview.
     */
    public static boolean isDirectMediaOrPdfUrl(@Nullable String rawUrl, @Nullable String contentType) {
        String ct = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (ct.startsWith("application/pdf") || ct.startsWith("image/")) {
            return true;
        }
        if (rawUrl == null) {
            return false;
        }
        String path = rawUrl.toLowerCase(Locale.ROOT);
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        return path.endsWith(".pdf")
                || path.endsWith(".jpg")
                || path.endsWith(".jpeg")
                || path.endsWith(".png")
                || path.endsWith(".webp");
    }

    /**
     * Checks Content-Length against a safe ceiling before downloading remote hero images.
     */
    public static boolean isAcceptableRemoteImageSize(long contentLengthBytes, long maxBytes) {
        if (contentLengthBytes < 0) {
            return true; // Unknown length: stream with bounded reader instead.
        }
        long cap = maxBytes > 0 ? maxBytes : DEFAULT_MAX_IMAGE_BYTES;
        return contentLengthBytes <= cap;
    }

    /**
     * Returns true when Content-Encoding is safely decodable without external codecs.
     */
    public static boolean isSupportedContentEncoding(@Nullable String contentEncoding) {
        if (contentEncoding == null || contentEncoding.trim().isEmpty()) {
            return true;
        }
        String lower = contentEncoding.trim().toLowerCase(Locale.ROOT);
        return "identity".equals(lower) || "gzip".equals(lower) || "deflate".equals(lower);
    }

    /**
     * Maps YouTube chapter timestamps onto matching parsed instruction steps.
     */
    @NonNull
    public static List<String> mapYouTubeChaptersToSteps(
            @Nullable List<String> steps,
            @Nullable List<ChapterMarker> chapters
    ) {
        List<String> out = new ArrayList<>();
        if (steps == null || steps.isEmpty()) {
            return out;
        }
        if (chapters == null || chapters.isEmpty()) {
            out.addAll(steps);
            return out;
        }
        for (String step : steps) {
            String lowerStep = step.toLowerCase(Locale.ROOT);
            int matchedSec = -1;
            for (ChapterMarker ch : chapters) {
                if (!ch.title.isEmpty() && lowerStep.contains(ch.title.toLowerCase(Locale.ROOT))) {
                    matchedSec = ch.seconds;
                    break;
                }
            }
            if (matchedSec >= 0) {
                int mins = matchedSec / 60;
                int secs = matchedSec % 60;
                out.add(String.format(Locale.US, "[%d:%02d] %s", mins, secs, step));
            } else {
                out.add(step);
            }
        }
        return out;
    }

    /**
     * Persists a per domain boilerplate cutoff phrase locally in SharedPreferences.
     */
    public static void saveDomainCleanupPhrase(@NonNull Context context, @NonNull String domain, @NonNull String phrase) {
        String key = normalizeDomainKey(domain);
        if (key.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_DOMAIN_RULES, Context.MODE_PRIVATE);
        if (phrase.trim().isEmpty()) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putString(key, phrase.trim()).apply();
        }
    }

    @NonNull
    public static String loadDomainCleanupPhrase(@NonNull Context context, @NonNull String domain) {
        String key = normalizeDomainKey(domain);
        if (key.isEmpty()) return "";
        SharedPreferences prefs = context.getSharedPreferences(PREFS_DOMAIN_RULES, Context.MODE_PRIVATE);
        return prefs.getString(key, "");
    }

    @NonNull
    public static String applyDomainCleanup(@Nullable String rawText, @Nullable String cutoffPhrase) {
        if (rawText == null || rawText.isEmpty()) {
            return "";
        }
        if (cutoffPhrase == null || cutoffPhrase.trim().isEmpty()) {
            return rawText;
        }
        String lowerText = rawText.toLowerCase(Locale.ROOT);
        String lowerPhrase = cutoffPhrase.trim().toLowerCase(Locale.ROOT);
        int idx = lowerText.indexOf(lowerPhrase);
        return idx >= 0 ? rawText.substring(0, idx).trim() : rawText;
    }

    @NonNull
    public static String extractUrlFromQrPayload(@Nullable String payload) {
        if (payload == null || payload.trim().isEmpty()) {
            return "";
        }
        Matcher m = URL_IN_TEXT_PATTERN.matcher(payload.trim());
        if (m.find()) {
            return stripTrackingParams(unwrapAmpUrl(m.group(1)));
        }
        return "";
    }

    @NonNull
    public static String normalizeDomainKey(@Nullable String domainOrUrl) {
        if (domainOrUrl == null || domainOrUrl.trim().isEmpty()) {
            return "";
        }
        String value = domainOrUrl.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("http://") || value.startsWith("https://")) {
            int start = value.indexOf("://") + 3;
            int end = value.indexOf('/', start);
            value = end >= 0 ? value.substring(start, end) : value.substring(start);
        }
        int colon = value.indexOf(':');
        if (colon >= 0) {
            value = value.substring(0, colon);
        }
        if (value.startsWith("www.")) {
            value = value.substring(4);
        }
        return value;
    }
}
