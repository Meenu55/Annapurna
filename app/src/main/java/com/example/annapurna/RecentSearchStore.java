// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Persists up to 5 recently submitted recipe search queries in
 * SharedPreferences,
 * newest first, with case-insensitive deduplication and no Room migration.
 */
public final class RecentSearchStore {

    static final String PREFS_NAME = "recent_searches";
    static final String KEY_QUERIES = "queries";
    static final int MAX_QUERIES = 5;

    private RecentSearchStore() {
    }

    public static List<String> load(Context context) {
        if (context == null) {
            return new ArrayList<>();
        }
        String raw = prefs(context).getString(KEY_QUERIES, "[]");
        return parseJsonArray(raw);
    }

    public static List<String> add(Context context, String rawQuery) {
        if (context == null) {
            return new ArrayList<>();
        }
        List<String> updated = updateHistory(load(context), rawQuery);
        save(context, updated);
        return updated;
    }

    public static void clear(Context context) {
        if (context == null) {
            return;
        }
        prefs(context).edit().remove(KEY_QUERIES).apply();
    }

    static List<String> updateHistory(List<String> existing, String rawQuery) {
        String trimmed = rawQuery != null ? rawQuery.trim() : "";
        List<String> result = new ArrayList<>();

        if (!trimmed.isEmpty()) {
            result.add(trimmed);
        }
        if (existing != null) {
            for (String item : existing) {
                if (result.size() >= MAX_QUERIES) {
                    break;
                }
                if (item == null) {
                    continue;
                }
                String clean = item.trim();
                if (!clean.isEmpty() && !containsIgnoreCase(result, clean)) {
                    result.add(clean);
                }
            }
        }
        return result;
    }

    static String toJsonString(List<String> queries) {
        JSONArray array = new JSONArray();
        if (queries != null) {
            for (String q : queries) {
                array.put(q);
            }
        }
        return array.toString();
    }

    static List<String> parseJsonArray(String rawJson) {
        List<String> result = new ArrayList<>();
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return result;
        }
        try {
            JSONArray array = new JSONArray(rawJson);
            for (int i = 0; i < array.length() && result.size() < MAX_QUERIES; i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty() && !containsIgnoreCase(result, value)) {
                    result.add(value);
                }
            }
        } catch (JSONException ignored) {
            // Corrupted preferences fall back cleanly to an empty list.
        }
        return result;
    }

    private static boolean containsIgnoreCase(List<String> items, String candidate) {
        for (String existing : items) {
            if (existing.equalsIgnoreCase(candidate)) {
                return true;
            }
        }
        return false;
    }

    private static void save(Context context, List<String> queries) {
        prefs(context).edit().putString(KEY_QUERIES, toJsonString(queries)).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}