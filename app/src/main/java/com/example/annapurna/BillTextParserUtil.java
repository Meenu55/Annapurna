// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure offline parser extracting pantry ready items, quantities, categories,
 * non food flags, and default expiry hints from pasted or OCR scanned grocery
 * bills, weighing scale stickers, JSON item lists, and order summaries.
 */
public final class BillTextParserUtil {

    public static final class ParsedBillItem {
        public final String name;
        public final String quantity;
        public final String category;
        public final int suggestedExpiryDays;
        public final boolean nonFood;
        public final int mergedCount;
        public final double price;

        public ParsedBillItem(String name, String quantity) {
            this(name, quantity,
                    ReceiptOcrEnhancerUtil.guessCategory(name),
                    ReceiptOcrEnhancerUtil.suggestDefaultExpiryDays(name),
                    ReceiptOcrEnhancerUtil.isLikelyNonFood(name),
                    1,
                    0.0);
        }

        public ParsedBillItem(
                String name,
                String quantity,
                String category,
                int suggestedExpiryDays,
                boolean nonFood,
                int mergedCount,
                double price) {
            this.name = name != null ? name.trim() : "";
            this.quantity = quantity != null && !quantity.trim().isEmpty()
                    ? quantity.trim()
                    : GroceryGroupingHelper.PANTRY_IN_STOCK;
            this.category = category != null && !category.trim().isEmpty() ? category.trim() : "Pantry";
            this.suggestedExpiryDays = Math.max(0, suggestedExpiryDays);
            this.nonFood = nonFood;
            this.mergedCount = Math.max(1, mergedCount);
            this.price = Math.max(0.0, price);
        }

        public ParsedBillItem withUpdates(String newName, String newQty, int newExpiryDays) {
            return new ParsedBillItem(
                    newName, newQty,
                    ReceiptOcrEnhancerUtil.guessCategory(newName),
                    newExpiryDays,
                    ReceiptOcrEnhancerUtil.isLikelyNonFood(newName),
                    this.mergedCount,
                    this.price);
        }
    }

    private static final Pattern QUANTITY_TAIL_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?\\s{0,3}(?:kg|kgs|g|gm|gms|grams?|ml|l|ltr|litre|liter|pcs?|pack|packs|pkt|packet|packets|dozen|doz|dz|bunch|bottle|bottles|box|jar|can|katori))\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PACK_OF_PATTERN = Pattern.compile(
            "\\bpack\\s{1,3}of\\s{1,3}(\\d{1,3})\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern MULTIPLIER_PREFIX_PATTERN = Pattern.compile(
            "^\\s{0,10}(\\d{1,3})\\s{0,6}[xX×]\\s{0,6}(.+)$");
    private static final Pattern MULTIPLIER_SUFFIX_PATTERN = Pattern.compile(
            "\\s{1,6}[xX×]\\s{0,6}(\\d{1,3})\\s{0,4}$");
    private static final Pattern TRAILING_PRICE_PATTERN = Pattern.compile(
            "(?:\\s{0,6}(?:[-–|:@]|mrp)?\\s{0,4}(?:₹|rs\\.?|inr|\\$)?\\s{0,4}\\d{1,6}(?:\\.\\d{1,2})?\\s{0,4}){1,4}$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CAPTURE_TRAILING_AMOUNT = Pattern.compile(
            "(?:₹|rs\\.?|inr)?\\s{0,4}(\\d{1,6}\\.\\d{2})\\s{0,4}$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_INDEX_PATTERN = Pattern.compile("^\\s{0,8}\\d{1,4}[.)]\\s{1,8}");
    private static final Pattern PROMO_TAG_PATTERN = Pattern.compile(
            "\\((?:\\d+%\\s{0,2}off|offer|combo|fresh|bestseller|saver|value\\s{0,2}pack)\\)|\\[(?:b1g1|offer|combo)\\]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE_ONLY_TAIL_PATTERN = Pattern.compile(
            "^\\s{0,6}(?:₹|rs\\.?|inr)?\\s{0,4}\\d{1,6}(?:\\.\\d{1,2})?(?:\\s{1,6}\\d{1,6}(?:\\.\\d{1,2})?){0,3}\\s{0,6}$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_QUANTITY_UNIT_PATTERN = Pattern.compile(
            "^\\d+(?:\\.\\d+)?\\s{0,3}(?:kg|kgs|g|gm|gms|ml|l|ltr|litre|liter|pcs?|pkt|pack|dozen|doz)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final String[] NOISE_CONTAINS = {
            "subtotal", "sub total", "grand total", "net total", "net payable", "bill total",
            "total amount", "amount paid", "to pay", "balance due", "change due", "cash tendered",
            "cgst", "sgst", "igst", "gst", "cess", "vat", "tax", "hsn", "sac",
            "delivery fee", "delivery charge", "handling fee", "handling charge",
            "packaging charge", "platform fee", "small cart fee", "convenience fee",
            "tip for", "surge fee", "rain fee", "late night fee",
            "discount", "savings", "you saved", "you save", "total saved", "saved rs", "save ₹", "save rs", "save inr",
            "coupon", "promo", "cashback", "wallet", "loyalty", "reward points",
            "round off", "rounding", "invoice", "tax invoice", "order summary", "weigh slip",
            "weighing slip", "weight sticker", "order id", "order #", "bill no",
            "receipt no", "transaction id", "txn id", "gstin", "fssai", "cin:", "pan:",
            "thank you", "visit again", "customer care", "helpline", "toll free",
            "paid via", "payment mode", "upi", "credit card", "debit card",
            "cash on delivery", "blinkit", "zepto", "instamart", "bigbasket", "bbnow",
            "swiggy", "zomato", "dmart", "reliance smart", "jiomart", "amazon fresh",
            "spencer", "star bazaar", "nature's basket", "vishal mega mart",
            "www.", "http://", "https://", "date:", "time:", "pin:", "pincode", "cashier:",
            "counter:", "terminal:", "card ending", "auth code", "mrp total"
    };

    private BillTextParserUtil() {
    }

    @NonNull
    public static List<ParsedBillItem> parseBillText(@Nullable String rawBillText) {
        return parseBillText(rawBillText, false, Collections.emptyMap());
    }

    /** Extracts deduplicated items with optional brand stripping and learned user aliases. */
    @NonNull
    public static List<ParsedBillItem> parseBillText(
            @Nullable String rawBillText,
            boolean stripBrands,
            @Nullable Map<String, String> learnedAliases) {
        if (rawBillText == null || rawBillText.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String normalizedAll = ReceiptAdvancedParserUtil.normalizeRegionalDigits(rawBillText);
        String trimmedAll = normalizedAll.trim();
        if (trimmedAll.startsWith("[") || trimmedAll.startsWith("{")) {
            List<ParsedBillItem> fromJson = parseSimpleJsonItems(trimmedAll);
            if (!fromJson.isEmpty()) return fromJson;
        }

        // #22 Cut off GST summary / footer promo blocks after item rows
        String bodyText = ReceiptAdvancedParserUtil.trimAfterFooterAnchor(normalizedAll);

        Map<String, ParsedBillItem> items = new LinkedHashMap<>();
        String[] rawLines = bodyText.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        List<String> mergedLines = mergeWrappedReceiptLines(rawLines);
        Map<String, String> aliases = learnedAliases != null ? learnedAliases : Collections.emptyMap();

        for (String candidateLine : mergedLines) {
            // #24 Check loose vegetable weighing scale sticker format first
            ParsedBillItem weighed = ReceiptAdvancedParserUtil.parseWeighingScaleLine(candidateLine);
            if (weighed != null) {
                String wName = stripBrands
                        ? ReceiptAdvancedParserUtil.stripBrandNoise(weighed.name) : weighed.name;
                wName = ReceiptAdvancedParserUtil.applyLearnedAliases(aliases, wName);
                putOrMergeItem(items, wName, weighed.quantity, 1, weighed.price);
                continue;
            }

            String line = ReceiptOcrEnhancerUtil.fixOcrConfusables(candidateLine);
            if (line.isEmpty() || line.length() < 2 || line.length() > 160) continue;
            if (isNoiseLine(line)) continue;

            line = line.replaceFirst("^[•\\-*+]{1,5}\\s{0,6}", "");
            line = LEADING_INDEX_PATTERN.matcher(line).replaceFirst("").trim();
            line = ReceiptOcrEnhancerUtil.stripLeadingBarcodeOrSku(line);
            line = PROMO_TAG_PATTERN.matcher(line).replaceAll("").trim();

            if (line.length() < 2 || isNoiseLine(line)) continue;

            double linePrice = extractTrailingDecimalPrice(line);

            int prefixMult = 1;
            String qtyPrefix = "";
            Matcher mult = MULTIPLIER_PREFIX_PATTERN.matcher(line);
            if (mult.matches()) {
                prefixMult = safeParseInt(mult.group(1));
                qtyPrefix = prefixMult + "x";
                line = mult.group(2).trim();
            }

            String unitQty = "";
            Matcher packOf = PACK_OF_PATTERN.matcher(line);
            if (packOf.find()) {
                unitQty = "pack of " + packOf.group(1);
                line = (line.substring(0, packOf.start()) + " " + line.substring(packOf.end()))
                        .replaceAll("\\s+", " ").trim();
            }

            String withoutPrice = TRAILING_PRICE_PATTERN.matcher(line).replaceFirst("").trim();

            Matcher suffMult = MULTIPLIER_SUFFIX_PATTERN.matcher(withoutPrice);
            if (suffMult.find() && qtyPrefix.isEmpty()) {
                prefixMult = safeParseInt(suffMult.group(1));
                qtyPrefix = prefixMult + "x";
                withoutPrice = withoutPrice.substring(0, suffMult.start()).trim();
            }

            withoutPrice = withoutPrice.replaceAll("(?i)\\b(?:rs\\.?|inr|mrp|rate|amt|qty)\\b", "")
                    .replace("₹", "")
                    .replaceAll("\\s+", " ")
                    .trim();

            Matcher qm = QUANTITY_TAIL_PATTERN.matcher(withoutPrice);
            if (qm.find()) {
                String foundUnit = qm.group(1).trim();
                unitQty = unitQty.isEmpty() ? foundUnit : (unitQty + " " + foundUnit);
                withoutPrice = (withoutPrice.substring(0, qm.start()) + " "
                        + withoutPrice.substring(qm.end()))
                        .replaceAll("\\s+", " ")
                        .replaceAll("^[\\s,\\-–:]{1,16}|[\\s,\\-–:]{1,16}$", "")
                        .trim();
            }

            String cleanName = withoutPrice
                    .replaceAll("^[\\s,\\-–:|/()*]{1,16}|[\\s,\\-–:|/()*]{1,16}$", "")
                    .replaceAll("\\s+", " ")
                    .trim();
            if (cleanName.length() < 2 || !containsLetter(cleanName)) continue;
            if (isNoiseLine(cleanName)) continue;

            if (stripBrands) {
                cleanName = ReceiptAdvancedParserUtil.stripBrandNoise(cleanName);
            }
            cleanName = ReceiptOcrEnhancerUtil.canonicalizeAliasIfHelpful(cleanName);
            cleanName = ReceiptAdvancedParserUtil.applyLearnedAliases(aliases, cleanName);

            String combinedQty = combineQuantity(qtyPrefix, unitQty);
            putOrMergeItem(items, cleanName, combinedQty, prefixMult, linePrice);
        }
        return new ArrayList<>(items.values());
    }

    private static void putOrMergeItem(
            Map<String, ParsedBillItem> items,
            String cleanName,
            String combinedQty,
            int prefixMult,
            double linePrice) {
        String dedupKey = cleanName.toLowerCase(Locale.ROOT);
        ParsedBillItem existing = items.get(dedupKey);
        if (existing == null) {
            items.put(dedupKey, new ParsedBillItem(
                    cleanName,
                    combinedQty,
                    ReceiptOcrEnhancerUtil.guessCategory(cleanName),
                    ReceiptOcrEnhancerUtil.suggestDefaultExpiryDays(cleanName),
                    ReceiptOcrEnhancerUtil.isLikelyNonFood(cleanName),
                    prefixMult,
                    linePrice));
        } else {
            int mergedCount = existing.mergedCount + prefixMult;
            String mergedQty = buildMergedQuantityLabel(existing.quantity, combinedQty, mergedCount);
            items.put(dedupKey, new ParsedBillItem(
                    existing.name,
                    mergedQty,
                    existing.category,
                    existing.suggestedExpiryDays,
                    existing.nonFood,
                    mergedCount,
                    existing.price + linePrice));
        }
    }

    private static List<String> mergeWrappedReceiptLines(String[] rawLines) {
        List<String> merged = new ArrayList<>();
        for (int i = 0; i < rawLines.length; i++) {
            String cur = rawLines[i] == null ? "" : rawLines[i].trim();
            if (cur.isEmpty()) continue;

            if (i + 1 < rawLines.length) {
                String next = rawLines[i + 1] == null ? "" : rawLines[i + 1].trim();
                boolean curHasPrice = CAPTURE_TRAILING_AMOUNT.matcher(cur).find()
                        || (TRAILING_PRICE_PATTERN.matcher(cur).find() && endsWithDigit(cur));
                boolean curHasQty = QUANTITY_TAIL_PATTERN.matcher(cur).find();
                boolean nextIsPriceOnly = !next.isEmpty() && PRICE_ONLY_TAIL_PATTERN.matcher(next).matches();
                boolean nextStartsWithUnit = !next.isEmpty()
                        && LEADING_QUANTITY_UNIT_PATTERN.matcher(next).find()
                        && !isNoiseLine(cur);
                boolean nextHasPrice = !next.isEmpty() && CAPTURE_TRAILING_AMOUNT.matcher(next).find();
                boolean nextStartsWithIndex = !next.isEmpty()
                        && (LEADING_INDEX_PATTERN.matcher(next).find()
                        || MULTIPLIER_PREFIX_PATTERN.matcher(next).matches());
                boolean looksLikeWrappedName = !curHasQty && !nextStartsWithIndex
                        && !isNoiseLine(next)
                        && nextHasPrice
                        && endsWithContinuationCue(cur);
                if (!curHasPrice && !isNoiseLine(cur)
                        && (nextIsPriceOnly || nextStartsWithUnit || looksLikeWrappedName)) {
                    merged.add(cur + " " + next);
                    i++;
                    continue;
                }
            }
            merged.add(cur);
        }
        return merged;
    }

    private static List<ParsedBillItem> parseSimpleJsonItems(String jsonRaw) {
        List<ParsedBillItem> out = new ArrayList<>();
        try {
            org.json.JSONArray arr;
            if (jsonRaw.startsWith("[")) {
                arr = new org.json.JSONArray(jsonRaw);
            } else {
                org.json.JSONObject root = new org.json.JSONObject(jsonRaw);
                arr = root.optJSONArray("items");
            }
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    String name = obj.optString("name", "").trim();
                    String qty = obj.optString("quantity", obj.optString("qty", "")).trim();
                    if (!name.isEmpty()) {
                        out.add(new ParsedBillItem(name, qty));
                    }
                } else {
                    String str = arr.optString(i, "").trim();
                    if (!str.isEmpty()) {
                        out.addAll(parseBillText(str));
                    }
                }
            }
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
        return out;
    }

    private static String buildMergedQuantityLabel(String existingQty, String newQty, int totalCount) {
        String baseUnit = existingQty.replaceAll("^\\d+x\\s{0,3}", "").trim();
        if (baseUnit.isEmpty() || GroceryGroupingHelper.PANTRY_IN_STOCK.equalsIgnoreCase(baseUnit)) {
            baseUnit = newQty.replaceAll("^\\d+x\\s{0,3}", "").trim();
        }
        if (baseUnit.isEmpty() || GroceryGroupingHelper.PANTRY_IN_STOCK.equalsIgnoreCase(baseUnit)) {
            return totalCount + "x";
        }
        return totalCount + "x " + baseUnit;
    }

    private static double extractTrailingDecimalPrice(String line) {
        Matcher m = CAPTURE_TRAILING_AMOUNT.matcher(line);
        if (m.find()) {
            return ReceiptOcrEnhancerUtil.parseIndianAmount(m.group(1));
        }
        return 0.0;
    }

    private static String combineQuantity(String prefix, String unitQty) {
        if (!prefix.isEmpty() && !unitQty.isEmpty()) return prefix + " " + unitQty;
        if (!unitQty.isEmpty()) return unitQty;
        if (!prefix.isEmpty()) return prefix;
        return GroceryGroupingHelper.PANTRY_IN_STOCK;
    }

    private static boolean isNoiseLine(String line) {
        String lower = line.toLowerCase(Locale.ROOT).trim();
        if ("total".equals(lower) || lower.startsWith("total ") || lower.startsWith("total:")
                || "qty".equals(lower) || "item".equals(lower) || "items".equals(lower)
                || "item name".equals(lower) || "description".equals(lower)
                || "price".equals(lower) || "amount".equals(lower) || "mrp".equals(lower)
                || "rate".equals(lower) || "particulars".equals(lower) || "sr no".equals(lower)) {
            return true;
        }
        if (lower.matches("^[\\-=*_./\\\\\\s]{3,}$")) return true;
        if (lower.matches("^\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{2,4}.*")) return true;
        if (lower.matches("^\\+?\\d[\\d\\s\\-]{8,14}$")) return true;
        if (lower.matches("^\\d{6,14}$")) return true;
        for (String noise : NOISE_CONTAINS) {
            if (lower.contains(noise)) return true;
        }
        return false;
    }

    private static boolean endsWithContinuationCue(String line) {
        if (line == null || line.isEmpty()) return false;
        if (line.endsWith("-") || line.endsWith("/")) return true;
        String[] parts = line.toLowerCase(Locale.ROOT).trim().split("\\s+");
        if (parts.length == 0 || parts.length > 5) return false;
        String last = parts[parts.length - 1];
        switch (last) {
            case "whole":
            case "wheat":
            case "fresh":
            case "organic":
            case "cow":
            case "toned":
            case "double":
            case "full":
            case "cream":
            case "low":
            case "fat":
            case "raw":
            case "red":
            case "green":
            case "black":
            case "white":
            case "brown":
            case "extra":
            case "virgin":
            case "roasted":
            case "salted":
            case "unsalted":
            case "amul":
            case "tata":
            case "aashirvaad":
            case "fortune":
            case "mother":
            case "dairy":
            case "basmati":
            case "plain":
            case "spicy":
            case "mild":
            case "mixed":
            case "fine":
            case "coarse":
            case "cold":
            case "pressed":
                return true;
            default:
                return false;
        }
    }

    private static boolean endsWithDigit(String s) {
        return !s.isEmpty() && Character.isDigit(s.charAt(s.length() - 1));
    }

    private static int safeParseInt(String s) {
        try {
            return Math.max(1, Integer.parseInt(s));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private static boolean containsLetter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetter(text.charAt(i))) return true;
        }
        return false;
    }
}
