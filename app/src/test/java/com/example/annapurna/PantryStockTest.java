// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PantryStockTest {
    @Test
    public void thresholdIncludesEqualityAndZero() {
        assertTrue(PantryStock.isLow("1 kg", "1.00"));
        assertTrue(PantryStock.isLow("0", "0"));
        assertTrue(PantryStock.isLow("250g", "500"));
        assertFalse(PantryStock.isLow("1.01 kg", "1"));
    }

    @Test
    public void acceptsDecimalAndLocalDigits() {
        assertTrue(PantryStock.isLow(" 0,5 l ", "0.5"));
        assertTrue(PantryStock.isLow("१ किलो", "२"));
        assertFalse(PantryStock.isLow("৩", "২"));
    }

    @Test
    public void ignoresUnsetOrAmbiguousQuantitiesAndInvalidLimits() {
        for (String value : new String[]{null, "", "In Stock", "-2", "1/2", "2 x 500g", "1.2.3"}) {
            assertFalse(PantryStock.isLow(value, "5"));
        }
        for (String limit : new String[]{null, "", " ", "-1", "2 kg", "NaN"}) {
            assertFalse(PantryStock.isLow("0", limit));
        }
    }

    @Test
    public void thresholdOnlyEditsLeaveStoredQuantitiesAlone() {
        assertFalse(PantryStock.changesQuantity("In Stock", ""));
        assertFalse(PantryStock.changesQuantity("2 packs", "2 packs"));
        assertFalse(PantryStock.changesQuantity("2 x 500g", "2 x 500g"));
        assertTrue(PantryStock.changesQuantity("2 packs", "1 pack"));
    }
}
