// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PantryStock {
    // Imported quantities may include a unit. The threshold is always in that unit.
    private static final String NUMBER = "(\\p{Nd}+(?:[.,]\\p{Nd}+)?)";
    private static final Pattern QUANTITY = Pattern.compile(NUMBER + "\\s*[\\p{L}\\p{M}]*");
    private static final Pattern LIMIT = Pattern.compile(NUMBER);

    private PantryStock() {}

    static BigDecimal parseQuantity(String text) {
        return parse(QUANTITY, text);
    }

    static BigDecimal parseLimit(String text) {
        return parse(LIMIT, text);
    }

    private static BigDecimal parse(Pattern pattern, String text) {
        if (text == null) return null;
        Matcher match = pattern.matcher(text.trim());
        if (!match.matches()) return null;
        try {
            return new BigDecimal(match.group(1).replace(',', '.'));
        } catch (NumberFormatException unsupportedDigits) {
            return null;
        }
    }

    // Blank means keep the stored quantity, including legacy free-form descriptions.
    static boolean changesQuantity(String original, String edited) {
        return !edited.isEmpty() && !edited.equals(original == null ? "" : original.trim());
    }

    static boolean isLow(String quantity, String threshold) {
        BigDecimal amount = parseQuantity(quantity);
        BigDecimal limit = parseLimit(threshold);
        return amount != null && limit != null && amount.compareTo(limit) <= 0;
    }
}
