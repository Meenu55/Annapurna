// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persists ETag / Last-Modified validators per normalized URL, tracks per host
 * rate limit cooldown deadlines, and summarizes queued links by domain.
 */
public final class ImportCacheAndRateLimitStore {

    private static final String PREFS_VALIDATORS = "annapurna_import_validators";
    private static final String PREFS_HOST_BACKOFF = "annapurna_host_backoff";

    private ImportCacheAndRateLimitStore() {
    }

    public static void storeValidators(
            @NonNull Context context,
            @Nullable String rawUrl,
            @Nullable String etag,
            @Nullable String lastModified
    ) {
        String key = LinkImportEnhancerUtil.stripTrackingParams(rawUrl);
        if (key.isEmpty()) return;
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS_VALIDATORS, Context.MODE_PRIVATE).edit();
        if (etag != null && !etag.trim().isEmpty()) {
            editor.putString("etag:" + key, etag.trim());
        }
        if (lastModified != null && !lastModified.trim().isEmpty()) {
            editor.putString("lm:" + key, lastModified.trim());
        }
        editor.apply();
    }

    @NonNull
    public static String getEtag(@NonNull Context context, @Nullable String rawUrl) {
        String key = LinkImportEnhancerUtil.stripTrackingParams(rawUrl);
        if (key.isEmpty()) return "";
        return context.getSharedPreferences(PREFS_VALIDATORS, Context.MODE_PRIVATE)
                .getString("etag:" + key, "");
    }

    @NonNull
    public static String getLastModified(@NonNull Context context, @Nullable String rawUrl) {
        String key = LinkImportEnhancerUtil.stripTrackingParams(rawUrl);
        if (key.isEmpty()) return "";
        return context.getSharedPreferences(PREFS_VALIDATORS, Context.MODE_PRIVATE)
                .getString("lm:" + key, "");
    }

    public static void recordHostBackoff(
            @NonNull Context context,
            @Nullable String rawUrl,
            long retryAfterMs,
            long nowMs
    ) {
        String host = LinkImportEnhancerUtil.normalizeDomainKey(rawUrl);
        if (host.isEmpty()) return;
        long waitMs = retryAfterMs > 0 ? Math.min(retryAfterMs, 60L * 60L * 1000L) : 60_000L;
        context.getSharedPreferences(PREFS_HOST_BACKOFF, Context.MODE_PRIVATE)
                .edit()
                .putLong(host, nowMs + waitMs)
                .apply();
    }

    public static boolean isHostCoolingDown(@NonNull Context context, @Nullable String rawUrl, long nowMs) {
        String host = LinkImportEnhancerUtil.normalizeDomainKey(rawUrl);
        if (host.isEmpty()) return false;
        long until = context.getSharedPreferences(PREFS_HOST_BACKOFF, Context.MODE_PRIVATE)
                .getLong(host, 0L);
        return until > nowMs;
    }

    /**
     * Groups queued URLs by normalized host for the offline queue review summary.
     */
    @NonNull
    public static Map<String, Integer> buildQueueDomainSummary(@Nullable List<String> urls) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (urls == null) {
            return counts;
        }
        for (String url : urls) {
            String detected = LinkImportEnhancerUtil.normalizeDomainKey(url);
            String host = detected.isEmpty() ? "other" : detected;
            counts.compute(host, (k, prev) -> prev != null ? prev + 1 : 1);
        }
        return counts;
    }

    @NonNull
    public static String formatQueueDomainSummary(@Nullable List<String> urls) {
        Map<String, Integer> map = buildQueueDomainSummary(urls);
        if (map.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.getKey()).append(": ").append(e.getValue());
        }
        return sb.toString();
    }
}
