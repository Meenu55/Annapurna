// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Privacy mode toggles, import preview summaries, metered data guards,
 * per domain reliability scorecards, cross platform fuzzy duplicate checks,
 * HTML fixture scrubbing for safe bug reports, and clipboard link pill preferences.
 */
public final class ImportPrivacyAndReliabilityUtil {

    private static final String PREFS = "annapurna_import_privacy_prefs";
    private static final String KEY_STRICT_PRIVACY = "strict_privacy_mode";
    private static final String KEY_WIFI_ONLY_QUEUE = "wifi_only_queue";
    private static final String KEY_CLIPBOARD_PROMPT = "clipboard_link_prompt";
    private static final String PREFS_SCORECARD = "annapurna_domain_reliability";

    private static final Pattern COOKIE_OR_SECRET_PATTERN = Pattern.compile(
            "(?i)(cookie|authorization|token|api[_-]?key|session|auth)\\s*[:=]\\s*[\"']?[^\"'\\s;&<>]+[\"']?"
    );
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
    );

    private ImportPrivacyAndReliabilityUtil() {
    }

    public static boolean isStrictPrivacyMode(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_STRICT_PRIVACY, false);
    }

    public static void setStrictPrivacyMode(@NonNull Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_STRICT_PRIVACY, enabled).apply();
    }

    public static boolean isWifiOnlyQueueEnabled(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_WIFI_ONLY_QUEUE, false);
    }

    public static void setWifiOnlyQueueEnabled(@NonNull Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_WIFI_ONLY_QUEUE, enabled).apply();
    }

    public static boolean isClipboardPromptEnabled(@NonNull Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_CLIPBOARD_PROMPT, false);
    }

    public static void setClipboardPromptEnabled(@NonNull Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_CLIPBOARD_PROMPT, enabled).apply();
    }

    /**
     * Checks whether the device currently has an unmetered network connection.
     */
    public static boolean isUnmeteredNetwork(@NonNull Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network active = cm.getActiveNetwork();
        if (active == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(active);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
    }

    /**
     * Formats a compact preview summary before saving or opening the full editor.
     */
    @NonNull
    public static String buildImportPreviewSummary(@Nullable WebRecipeParserUtil.ParsedWebRecipe parsed) {
        if (parsed == null) return "";
        int ingCount = UiPolishHelper.countNonEmptyLines(parsed.ingredients);
        int stepCount = UiPolishHelper.countNonEmptyLines(parsed.instructions);
        StringBuilder sb = new StringBuilder();
        if (!parsed.name.isEmpty()) sb.append(parsed.name);
        if (ingCount > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(ingCount).append(" ing");
        }
        if (stepCount > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(stepCount).append(" steps");
        }
        if (!parsed.calories.isEmpty()) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(parsed.calories).append(" kcal");
        }
        return sb.toString();
    }

    /**
     * Records a local import success or failure count per normalized domain.
     */
    public static void recordDomainOutcome(@NonNull Context context, @Nullable String rawUrl, boolean succeeded) {
        String host = normalizeDomainKey(rawUrl);
        if (host.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_SCORECARD, Context.MODE_PRIVATE);
        int ok = prefs.getInt("ok:" + host, 0);
        int total = prefs.getInt("total:" + host, 0);
        prefs.edit()
                .putInt("ok:" + host, succeeded ? ok + 1 : ok)
                .putInt("total:" + host, total + 1)
                .apply();
    }

    @NonNull
    private static String normalizeDomainKey(@Nullable String domainOrUrl) {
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
        return value.startsWith("www.") ? value.substring(4) : value;
    }

    /**
     * Formats local per domain reliability stats ("example.com: 4 of 5 succeeded").
     */
    @NonNull
    public static String formatDomainReliabilityScorecard(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_SCORECARD, Context.MODE_PRIVATE);
        Map<String, ?> all = prefs.getAll();
        StringBuilder sb = new StringBuilder();
        for (String key : all.keySet()) {
            if (!key.startsWith("total:")) continue;
            String host = key.substring(6);
            int total = prefs.getInt(key, 0);
            int ok = prefs.getInt("ok:" + host, 0);
            if (total <= 0) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(host).append(": ").append(ok).append(" of ").append(total);
        }
        return sb.toString();
    }

    /**
     * Finds a likely cross platform duplicate recipe using token Jaccard similarity.
     */
    @Nullable
    public static RecipeEntity findFuzzyDuplicateRecipe(
            @Nullable String candidateTitle,
            @Nullable List<RecipeEntity> existingRecipes
    ) {
        if (candidateTitle == null || candidateTitle.trim().isEmpty()
                || existingRecipes == null || existingRecipes.isEmpty()) {
            return null;
        }
        Set<String> targetTokens = tokenize(candidateTitle);
        if (targetTokens.isEmpty()) return null;
        RecipeEntity best = null;
        double bestScore = 0.0;
        for (RecipeEntity recipe : existingRecipes) {
            if (recipe == null || recipe.getName() == null) continue;
            Set<String> tokens = tokenize(recipe.getName());
            if (tokens.isEmpty()) continue;
            int intersection = 0;
            for (String t : targetTokens) {
                if (tokens.contains(t)) intersection++;
            }
            int union = targetTokens.size() + tokens.size() - intersection;
            double jaccard = union > 0 ? (double) intersection / union : 0.0;
            if (jaccard >= 0.72 && jaccard > bestScore) {
                bestScore = jaccard;
                best = recipe;
            }
        }
        return best;
    }

    @NonNull
    private static Set<String> tokenize(@NonNull String text) {
        Set<String> out = new HashSet<>();
        String normalized = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
        for (String part : normalized.split("\\s+")) {
            if (part.length() >= 3) {
                out.add(part);
            }
        }
        return out;
    }

    /**
     * Scrubs cookies, auth headers, tokens, and email addresses from HTML before bug report sharing.
     */
    @NonNull
    public static String anonymizeHtmlFixture(@Nullable String rawHtml) {
        if (rawHtml == null || rawHtml.isEmpty()) {
            return "";
        }
        String scrubbed = COOKIE_OR_SECRET_PATTERN.matcher(rawHtml).replaceAll("$1=[REDACTED]");
        scrubbed = EMAIL_PATTERN.matcher(scrubbed).replaceAll("[REDACTED_EMAIL]");
        if (scrubbed.length() > 30_000) {
            return scrubbed.substring(0, 30_000);
        }
        return scrubbed;
    }

    /**
     * Returns true when background queue retry is permitted under current Wi Fi policy.
     */
    public static boolean canDrainQueueNow(@NonNull Context context) {
        if (!ImportQueueStore.isOnline(context)) {
            return false;
        }
        if (isWifiOnlyQueueEnabled(context)) {
            return isUnmeteredNetwork(context);
        }
        return true;
    }
}
