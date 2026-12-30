// SPDX-License-Identifier: MIT
package com.example.annapurna;

import android.os.Build;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Pure JVM tests for {@link NotificationPermissionHelper} decision logic (#380). */
public class NotificationPermissionHelperTest {

    @Test
    public void requiresRuntimePermission_onlyOnTiramisuAndAbove() {
        assertFalse(NotificationPermissionHelper.requiresRuntimePermission(Build.VERSION_CODES.N));
        assertFalse(NotificationPermissionHelper.requiresRuntimePermission(Build.VERSION_CODES.S_V2));
        assertTrue(NotificationPermissionHelper.requiresRuntimePermission(Build.VERSION_CODES.TIRAMISU));
        assertTrue(NotificationPermissionHelper.requiresRuntimePermission(Build.VERSION_CODES.VANILLA_ICE_CREAM));
    }

    @Test
    public void shouldShowRationale_falseOnOlderAndroidVersions() {
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.N, false, false));
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.S_V2, false, false));
    }

    @Test
    public void shouldShowRationale_trueBeforeFirstRequestOnApi33Plus() {
        assertTrue(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.TIRAMISU, false, false));
        assertTrue(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.VANILLA_ICE_CREAM, false, false));
    }

    @Test
    public void shouldShowRationale_falseWhenPermissionAlreadyGranted() {
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.TIRAMISU, true, false));
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.TIRAMISU, true, true));
    }

    @Test
    public void shouldShowRationale_falseAfterPriorPromptOrDenial() {
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.TIRAMISU, false, true));
        assertFalse(NotificationPermissionHelper.shouldShowRationaleBeforeRequest(
                Build.VERSION_CODES.VANILLA_ICE_CREAM, false, true));
    }

    @Test
    public void shouldRecordPromptedOnResult_recordsOnlyDenial() {
        assertTrue(NotificationPermissionHelper.shouldRecordPromptedOnResult(false));
        assertFalse(NotificationPermissionHelper.shouldRecordPromptedOnResult(true));
    }
}
