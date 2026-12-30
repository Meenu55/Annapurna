// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Application;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class RecentSearchStoreTest {

    private Context context;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences(RecentSearchStore.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @Test
    public void updateHistory_ignoresBlankQueries() {
        List<String> existing = Arrays.asList("Dal", "Poha");
        assertEquals(existing, RecentSearchStore.updateHistory(existing, ""));
        assertEquals(existing, RecentSearchStore.updateHistory(existing, "   "));
        assertEquals(existing, RecentSearchStore.updateHistory(existing, null));
    }

    @Test
    public void updateHistory_deduplicatesCaseInsensitivelyAndMovesToFront() {
        List<String> existing = Arrays.asList("Poha", "dal", "Chai");
        List<String> updated = RecentSearchStore.updateHistory(existing, "  DAL ");

        assertEquals(Arrays.asList("DAL", "Poha", "Chai"), updated);
    }

    @Test
    public void updateHistory_capsAtFiveNewestFirst() {
        List<String> existing = Arrays.asList("Q5", "Q4", "Q3", "Q2", "Q1");
        List<String> updated = RecentSearchStore.updateHistory(existing, "Q6");

        assertEquals(RecentSearchStore.MAX_QUERIES, updated.size());
        assertEquals(Arrays.asList("Q6", "Q5", "Q4", "Q3", "Q2"), updated);
    }

    @Test
    public void loadAddClear_persistsOrderAndHandlesCorruptJson() {
        assertTrue(RecentSearchStore.load(context).isEmpty());

        RecentSearchStore.add(context, "Paneer");
        RecentSearchStore.add(context, "Rice, Dal");
        RecentSearchStore.add(context, "paneer");
        assertEquals(Arrays.asList("paneer", "Rice, Dal"), RecentSearchStore.load(context));

        RecentSearchStore.clear(context);
        assertTrue(RecentSearchStore.load(context).isEmpty());

        assertTrue(RecentSearchStore.parseJsonArray("not-json").isEmpty());
        assertEquals(Collections.emptyList(), RecentSearchStore.parseJsonArray(""));
    }
}