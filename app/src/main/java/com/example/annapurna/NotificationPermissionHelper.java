// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Coordinates the optional {@code POST_NOTIFICATIONS} runtime permission flow on Android 13+.
 * Shows a localized rationale dialog before the first permission request, respects denial
 * without repeated prompting, and is a no-op on older Android versions.
 */
public final class NotificationPermissionHelper {

    public static final String KEY_NOTIFICATION_PERMISSION_PROMPTED =
            "notification_permission_prompted";

    private NotificationPermissionHelper() {
    }

    /** Returns {@code true} on Android 13 (API 33) and above where runtime permission applies. */
    public static boolean requiresRuntimePermission(int sdkInt) {
        return sdkInt >= Build.VERSION_CODES.TIRAMISU;
    }

    /**
     * Pure decision rule for whether to display the pre-permission rationale dialog.
     *
     * @param sdkInt            Android SDK version integer
     * @param permissionGranted whether {@code POST_NOTIFICATIONS} is already granted
     * @param alreadyPrompted   whether the user has already responded to the rationale or denied
     */
    public static boolean shouldShowRationaleBeforeRequest(
            int sdkInt, boolean permissionGranted, boolean alreadyPrompted) {
        return requiresRuntimePermission(sdkInt) && !permissionGranted && !alreadyPrompted;
    }

    public static boolean shouldRecordPromptedOnResult(boolean granted) {
        return !granted;
    }

    /** Returns {@code true} if notifications are permitted or runtime permission is not required. */
    public static boolean isPermissionGranted(Context context) {
        if (!requiresRuntimePermission(Build.VERSION.SDK_INT)) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasBeenPrompted(Context context) {
        return ThemeHelper.getPrefs(context)
                .getBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, false);
    }

    public static void markPrompted(Context context) {
        ThemeHelper.getPrefs(context)
                .edit()
                .putBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, true)
                .apply();
    }

    /** Persists denial when the system permission callback reports the permission was denied. */
    public static void onPermissionResult(Context context, boolean granted) {
        if (shouldRecordPromptedOnResult(granted)) {
            markPrompted(context);
        }
    }

    /**
     * Shows the localized rationale dialog before the first {@code POST_NOTIFICATIONS} request.
     * Does nothing on Android versions below API 33, when permission is already granted, or after
     * the user has already declined or been prompted.
     *
     * @return {@code true} if the rationale dialog was displayed
     */
    public static boolean requestIfNeeded(
            Activity activity, ActivityResultLauncher<String> launcher) {
        if (activity == null || launcher == null
                || activity.isFinishing() || activity.isDestroyed()) {
            return false;
        }
        if (!shouldShowRationaleBeforeRequest(
                Build.VERSION.SDK_INT, isPermissionGranted(activity), hasBeenPrompted(activity))) {
            return false;
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.dialog_notification_rationale_title)
                .setMessage(R.string.dialog_notification_rationale_message)
                .setPositiveButton(R.string.action_allow, (dialog, which) -> {
                    markPrompted(activity);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
                    }
                })
                .setNegativeButton(R.string.action_not_now, (dialog, which) ->
                        markPrompted(activity))
                .setOnCancelListener(dialog -> markPrompted(activity))
                .show();
        return true;
    }
}
