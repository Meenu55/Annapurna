// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.appwidget.AppWidgetManager;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.util.concurrent.PausedExecutorService;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAppWidgetManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(application = TodayMealWidgetProviderTest.WidgetApp.class, sdk = 35)
public class TodayMealWidgetProviderTest {
    public static class WidgetApp extends AnnapurnaApp {
        final PausedExecutorService disk = new PausedExecutorService();

        @Override
        public void onCreate() {
            // Skip unrelated startup work.
        }

        @Override
        public PausedExecutorService getDiskIOExecutor() {
            return disk;
        }
    }

    @Test
    public void hindiUsesSharedExecutorAndLocalizedLabels() {
        checkWidget("hi", "आज का भोजन", "दोपहर");
    }

    @Test
    public void marathiUsesSharedExecutorAndLocalizedLabels() {
        checkWidget("mr", "आजचे जेवण", "दुपार");
    }

    private void checkWidget(String language, String title, String lunch) {
        WidgetApp app = (WidgetApp) RuntimeEnvironment.getApplication();
        LanguageHelper.saveAndApplyLanguage(app, language);
        ShadowAppWidgetManager widgets = shadowOf(AppWidgetManager.getInstance(app));
        int id = widgets.createWidget(TodayMealWidgetProvider.class, R.layout.widget_today_meals);

        assertEquals(1, app.disk.runAll());
        View widget = widgets.getViewFor(id);
        TextView heading = widget.findViewById(R.id.tvWidgetTitle);
        TextView meal = widget.findViewById(R.id.tvWidgetLunch);
        String day = new SimpleDateFormat("EEEE", Locale.forLanguageTag(language)).format(new Date());
        assertEquals(title + " (" + day + ")", heading.getText().toString());
        assertTrue(meal.getText().toString().startsWith(lunch + ": "));
    }
}
