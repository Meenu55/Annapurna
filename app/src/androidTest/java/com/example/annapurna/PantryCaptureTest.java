// SPDX-License-Identifier: MIT
package com.example.annapurna;

import android.accessibilityservice.AccessibilityService;
import android.app.Instrumentation;
import android.app.LocaleManager;
import android.app.NotificationManager;
import android.app.UiAutomation;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.LocaleList;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicReference;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PantryCaptureTest {
    private final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    private final Context app = inst.getTargetContext();
    private final UiAutomation ui = inst.getUiAutomation();

    private void capture(String name) throws Exception {
        inst.waitForIdleSync();
        SystemClock.sleep(900);
        Bitmap screen = ui.takeScreenshot();
        assertNotNull(screen);
        try (FileOutputStream out = app.openFileOutput(name + ".png", Context.MODE_PRIVATE)) {
            assertTrue(screen.compress(Bitmap.CompressFormat.PNG, 100, out));
        } finally {
            screen.recycle();
        }
    }

    // Only respond to the emulator launcher's ANR. Leave any app ANR visible.
    private boolean waitForQuickstep() {
        AccessibilityNodeInfo root = ui.getRootInActiveWindow();
        if (root == null || !"android".contentEquals(String.valueOf(root.getPackageName()))
                || root.findAccessibilityNodeInfosByText("Quickstep").isEmpty()) return false;
        for (AccessibilityNodeInfo button : root.findAccessibilityNodeInfosByText("Wait")) {
            if ("Wait".equals(String.valueOf(button.getText()))
                    && button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                System.out.println("Selected Wait on the Quickstep dialog");
                SystemClock.sleep(1500);
                return true;
            }
        }
        return false;
    }

    private void awaitText(String label) {
        long until = SystemClock.uptimeMillis() + 35000;
        while (true) {
            if (SystemClock.uptimeMillis() < until && waitForQuickstep()) continue;
            try {
                onView(withText(label)).check(matches(isDisplayed()));
                return;
            } catch (RuntimeException | AssertionError e) {
                if (SystemClock.uptimeMillis() >= until) throw e;
                SystemClock.sleep(250);
            }
        }
    }

    @Test public void capturePantry() throws Exception {
        waitForQuickstep();
        String lang = InstrumentationRegistry.getArguments().getString("pantryLang", "en");
        app.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(lang));
        SystemClock.sleep(900);
        String rice = lang.equals("hi") ? "चावल" : lang.equals("mr") ? "तांदूळ" : "Rice";
        AppDatabase.getInstance(app).pantryDao().insertPantryItem(new PantryItemEntity(rice, "2 kg"));
        try (ActivityScenario<GroceryListActivity> scene = ActivityScenario.launch(GroceryListActivity.class)) {
            AtomicReference<Context> activity = new AtomicReference<>();
            scene.onActivity(a -> {
                activity.set(a);
                a.findViewById(R.id.btnManagePantry).performClick();
            });
            Context context = activity.get();
            assertEquals(lang, context.getResources().getConfiguration().getLocales().get(0).getLanguage());
            inst.waitForIdleSync();
            SystemClock.sleep(800);
            String edit = context.getString(R.string.pantry_stock_edit);
            awaitText(edit);
            capture("00-before");
            onView(withText(edit)).perform(click());
            onView(withHint(context.getString(R.string.pantry_stock_quantity))).perform(replaceText("0.5 kg"), closeSoftKeyboard());
            onView(withHint(context.getString(R.string.pantry_stock_threshold)))
                    .perform(replaceText("1"), closeSoftKeyboard());
            capture("01-editor");
            onView(withId(android.R.id.button1)).perform(click());
            String low = context.getString(R.string.pantry_stock_low);
            awaitText(low);
            capture("02-low-stock");
            NotificationManager nm = app.getSystemService(NotificationManager.class);
            boolean posted = false;
            for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) {
                if ("annapurna_pantry_stock".equals(n.getTag())) posted = true;
            }
            assertTrue("No low-stock notification", posted);
            assertTrue(ui.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS));
            SystemClock.sleep(1200);
            capture("03-notification");
        }
    }
}
