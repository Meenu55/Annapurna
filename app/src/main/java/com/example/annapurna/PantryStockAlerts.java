// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.util.Set;

final class PantryStockAlerts {
    private static final String CHANNEL = "annapurna_pantry_stock";
    private final Context context;
    private final SharedPreferences settings;
    private final NotificationManager manager;

    PantryStockAlerts(Context context) {
        this.context = context.getApplicationContext();
        settings = this.context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE);
        manager = this.context.getSystemService(NotificationManager.class);
    }

    String threshold(int id) {
        return settings.getString("limit_" + id, "");
    }

    // Called on the main thread. Keep the flag across refreshes, Undo and app restarts.
    void check(PantryItemEntity item) {
        int id = item.getId();
        String key = "sent_" + id;
        // Marking an ingredient used leaves its previous quantity on the row.
        String quantity = item.isAvailable() ? item.getQuantity() : "0";
        if (!PantryStock.isLow(quantity, threshold(id))) {
            if (settings.getBoolean(key, false)) {
                settings.edit().remove(key).apply();
                cancel(id);
            }
            return;
        }
        if (settings.getBoolean(key, false) || manager == null || !manager.areNotificationsEnabled()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;

        String title = context.getString(R.string.pantry_stock_low);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
            if (channel == null) {
                manager.createNotificationChannel(new NotificationChannel(
                        CHANNEL, title, NotificationManager.IMPORTANCE_DEFAULT));
            } else if (channel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                return;
            }
        }
        Intent open = new Intent(context, GroceryListActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent action = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE);
        manager.notify(CHANNEL, id, new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_grocery_list)
                .setContentTitle(title)
                .setContentText(context.getString(R.string.pantry_stock_summary,
                        item.getName(), item.isAvailable() ? quantity
                                : context.getString(R.string.pantry_stock_unavailable)))
                .setContentIntent(action)
                .setAutoCancel(true)
                .build());
        settings.edit().putBoolean(key, true).apply();
    }

    void removeOrphans(Set<Integer> liveIds) {
        for (String key : settings.getAll().keySet()) {
            if (!key.startsWith("limit_") && !key.startsWith("sent_")) continue;
            try {
                int id = Integer.parseInt(key.substring(key.indexOf('_') + 1));
                if (!liveIds.contains(id)) forget(id);
            } catch (NumberFormatException malformed) {
                settings.edit().remove(key).apply();
            }
        }
    }

    // Delivery state belongs to this device. Never inherit it from a reused ID.
    void restore(PantryItemEntity item, String threshold) {
        forget(item.getId());
        if (PantryStock.parseLimit(threshold) == null) return;
        setThreshold(item.getId(), threshold);
        check(item);
    }

    void setThreshold(int id, String value) {
        SharedPreferences.Editor edit = settings.edit();
        if (value.isEmpty()) edit.remove("limit_" + id);
        else edit.putString("limit_" + id, value);
        edit.apply();
    }

    // A removal becomes permanent once the dialog no longer offers Undo.
    void forget(int id) {
        settings.edit().remove("limit_" + id).remove("sent_" + id).apply();
        cancel(id);
    }

    void cancel(int id) {
        if (manager != null) manager.cancel(CHANNEL, id);
    }
}
