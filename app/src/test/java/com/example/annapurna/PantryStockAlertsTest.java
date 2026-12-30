// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.Application;
import android.app.NotificationManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class PantryStockAlertsTest {
    private Application app;
    private NotificationManager manager;
    private PantryStockAlerts alerts;
    private PantryItemEntity rice;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        manager = app.getSystemService(NotificationManager.class);
        manager.cancelAll();
        alerts = new PantryStockAlerts(app);
        rice = new PantryItemEntity("Rice", "1 kg");
        rice.setId(1);
        alerts.setThreshold(1, "1");
    }

    private int count() {
        return Shadows.shadowOf(manager).getAllNotifications().size();
    }

    @Test
    public void dismissedAlertStaysQuietUntilRestocked() {
        alerts.check(rice);
        assertEquals(1, count());
        manager.cancelAll();
        alerts = new PantryStockAlerts(app);
        alerts.check(rice);
        rice.setQuantity("0.5 kg");
        alerts.check(rice);
        assertEquals(0, count());
        rice.setQuantity("2 kg");
        alerts.check(rice);
        assertEquals(0, count());
        rice.setQuantity("1 kg");
        alerts.check(rice);
        assertEquals(1, count());
    }

    @Test
    public void thresholdsAndCancellationAreIndependent() {
        PantryItemEntity milk = new PantryItemEntity("Milk", "2 l");
        milk.setId(2);
        alerts.check(rice);
        alerts.check(milk);
        assertEquals(1, count());
        alerts.setThreshold(2, "2");
        alerts.check(milk);
        assertEquals(2, count());
        alerts.setThreshold(1, "");
        alerts.check(rice);
        assertEquals(1, count());
        alerts.forget(2);
        assertEquals("", alerts.threshold(2));
        assertEquals(0, count());
    }

    @Test
    public void deniedPermissionDoesNotConsumeAlert() {
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        alerts.check(rice);
        assertEquals(0, count());
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        alerts.check(rice);
        assertEquals(1, count());
    }

    @Test
    public void usingLastIngredientAlertsOnceUntilRestocked() {
        rice.setQuantity("5 kg");
        alerts.check(rice);
        assertEquals(0, count());
        rice.setAvailable(false);
        alerts.check(rice);
        assertEquals(1, count());
        manager.cancelAll();
        alerts.check(rice);
        assertEquals(0, count());
        rice.setAvailable(true);
        alerts.check(rice);
        rice.setAvailable(false);
        alerts.check(rice);
        assertEquals(1, count());
    }

    @Test
    public void restoreDropsOrphansAndRechecksTheNewId() {
        alerts.check(rice);
        alerts.setThreshold(2, "4");
        alerts.removeOrphans(java.util.Collections.singleton(2));
        assertEquals("", alerts.threshold(1));
        assertEquals("4", alerts.threshold(2));
        assertEquals(0, count());
        rice.setId(9);
        alerts.restore(rice, "2");
        assertEquals("2", alerts.threshold(9));
        assertEquals(1, count());
        alerts.restore(rice, null);
        assertEquals("", alerts.threshold(9));
        assertEquals(0, count());
    }
}
