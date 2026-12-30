// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure offline intelligence helpers for receipt photo OCR reconstruction,
 * OCR confusable fixing, QR and barcode payload classification, store and
 * total extraction, non food detection, Hindi/Hinglish shorthand cleanup,
 * and smart category/expiry prediction.
 */
public final class ReceiptOcrEnhancerUtil {

    private static final Pattern TOTAL_LINE_PATTERN = Pattern.compile(
            "(?i)(?:grand\\s{0,3}total|net\\s{0,3}(?:total|amount|payable)|amount\\s{0,3}paid|bill\\s{0,3}total|total\\s{0,3}payable|to\\s{0,3}pay|total\\s{0,3}amount|^\\s{0,5}total\\b)[^\\d]{0,20}(?:₹|rs\\.?|inr)?\\s{0,5}(\\d{1,7}(?:[.,]\\d{1,2})?)");
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\b(\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{2,4})\\b");
    private static final Pattern BARCODE_ONLY_PATTERN = Pattern.compile("^\\s{0,6}\\d{8,14}\\s{0,6}$");
    private static final Pattern LEADING_EAN_SKU_PATTERN = Pattern.compile(
            "^\\s{0,5}(?:\\d{6,14}|sku[\\-:]?[a-z0-9]{2,12}|hsn[\\-:]?\\d{4,8})\\s{1,6}",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_PATTERN = Pattern.compile(
            "https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]{4,300}",
            Pattern.CASE_INSENSITIVE);

    private static final List<String> KNOWN_STORES = Arrays.asList(
            "Blinkit", "Zepto", "Instamart", "BigBasket", "DMart", "JioMart",
            "Reliance Smart", "Amazon Fresh", "Spencer's", "More Supermarket",
            "Star Bazaar", "Nature's Basket", "Metro Cash", "Vishal Mega Mart",
            "Swiggy", "Zomato", "Flipkart Grocery", "BBNow", "Ratnadeep", "Nilgiris"
    );

    private static final List<String> NON_FOOD_KEYWORDS = Arrays.asList(
            "detergent", "surf excel", "ariel", "tide", "rin bar", "vim", "pril",
            "harpic", "lizol", "colin", "phenyl", "bleach", "dishwash", "scrubber",
            "sponge", "toothpaste", "colgate", "pepsodent", "toothbrush", "mouthwash",
            "soap", "dettol", "lifebuoy", "lux", "dove", "shampoo", "conditioner",
            "body wash", "face wash", "deodorant", "lotion", "tissue", "toilet paper",
            "napkin", "aluminum foil", "aluminium foil", "cling wrap", "garbage bag",
            "trash bag", "battery", "duracell", "diaper", "sanitary", "mosquito",
            "good knight", "all out", "hit spray", "agarbatti", "incense", "matchbox",
            "camphor", "pet food", "pedigree", "whiskas", "carry bag", "paper bag",
            "fabric softener", "comfort", "floor cleaner", "handwash", "sanitizer"
    );

    private static final Map<String, String> ALIAS_MAP = buildAliasMap();

    private ReceiptOcrEnhancerUtil() {
    }

    /** Positioned text line box used to reconstruct multi column receipts. */
    public static final class PositionedLine {
        public final String text;
        public final int left;
        public final int top;
        public final int right;
        public final int bottom;

        public PositionedLine(@NonNull String text, int left, int top, int right, int bottom) {
            this.text = text.trim();
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        public int centerY() {
            return (top + bottom) / 2;
        }

        public int height() {
            return Math.max(1, bottom - top);
        }
    }

    /** Reconstructs visual rows by grouping overlapping Y positions left to right. */
    @NonNull
    public static String reconstructSpatialRows(@Nullable List<PositionedLine> lines) {
        if (lines == null || lines.isEmpty()) return "";
        List<PositionedLine> clean = new ArrayList<>();
        for (PositionedLine l : lines) {
            if (l != null && !l.text.isEmpty()) {
                clean.add(l);
            }
        }
        if (clean.isEmpty()) return "";

        clean.sort(Comparator.comparingInt(PositionedLine::centerY)
                .thenComparingInt(a -> a.left));

        List<List<PositionedLine>> rows = new ArrayList<>();
        for (PositionedLine line : clean) {
            List<PositionedLine> matchedRow = null;
            for (int r = rows.size() - 1; r >= Math.max(0, rows.size() - 4); r--) {
                List<PositionedLine> candidate = rows.get(r);
                PositionedLine anchor = candidate.get(0);
                int tolerance = Math.max(10, Math.min(anchor.height(), line.height()) * 3 / 5);
                if (Math.abs(line.centerY() - anchor.centerY()) <= tolerance) {
                    matchedRow = candidate;
                    break;
                }
            }
            if (matchedRow == null) {
                matchedRow = new ArrayList<>();
                rows.add(matchedRow);
            }
            matchedRow.add(line);
        }

        StringBuilder out = new StringBuilder();
        for (List<PositionedLine> row : rows) {
            row.sort(Comparator.comparingInt(a -> a.left));
            if (out.length() > 0) out.append('\n');
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) out.append(' ');
                out.append(row.get(i).text);
            }
        }
        return out.toString();
    }

    /** Fixes frequent thermal receipt OCR digit/letter confusables in units and prices. */
    @NonNull
    public static String fixOcrConfusables(@Nullable String line) {
        if (line == null || line.isEmpty()) return "";
        String s = line
                .replace('\u00A0', ' ')
                .replace("₹", "₹ ")
                .replaceAll("(?i)\\bsave\\s+₹\\s+", "save ₹")
                .replaceAll("(?i)\\bR[5S]\\.?\\s{0,3}(?=\\d)", "Rs ")
                .replaceAll("(?i)\\b1\\s{0,2}l\\b", "1 l")
                .replaceAll("(?i)(?<=\\d)[O](?=(?:\\d|g|gm|kg|ml|l)\\b)", "0")
                .replaceAll("(?i)(?<=\\d)[O](?=\\d)", "0")
                .replaceAll("(?i)\\bl\\s{0,2}(kg|g|gm|ml)\\b", "1 $1")
                .replaceAll("(?i)(\\d)rn[l1]\\b", "$1ml")
                .replaceAll("(?i)(\\d)\\s{0,2}k[9q]\\b", "$1 kg")
                .replaceAll("(?i)(\\d)\\s{0,2}[9q]m\\b", "$1 gm")
                .replaceAll("\\s+", " ")
                .trim();
        return s;
    }

    /** Removes leading EAN/UPC barcode digits or SKU/HSN tags from receipt rows. */
    @NonNull
    public static String stripLeadingBarcodeOrSku(@Nullable String line) {
        if (line == null || line.isEmpty()) return "";
        return LEADING_EAN_SKU_PATTERN.matcher(line).replaceFirst("").trim();
    }

    /** Canonicalizes common Indian receipt shorthand while keeping original words legible. */
    @NonNull
    public static String canonicalizeAliasIfHelpful(@Nullable String name) {
        if (name == null) return "";
        String trimmed = name.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : ALIAS_MAP.entrySet()) {
            if (lower.equals(entry.getKey())) {
                return entry.getValue();
            }
        }
        return trimmed;
    }

    /** True when the item looks like household/personal care rather than kitchen food. */
    public static boolean isLikelyNonFood(@Nullable String itemName) {
        if (itemName == null || itemName.trim().isEmpty()) return false;
        String lower = itemName.toLowerCase(Locale.ROOT);
        for (String kw : NON_FOOD_KEYWORDS) {
            if (lower.contains(kw)) return true;
        }
        return false;
    }

    /** Predicts a clean pantry category label for display and expiry estimation. */
    @NonNull
    public static String guessCategory(@Nullable String itemName) {
        if (itemName == null || itemName.trim().isEmpty()) return "Pantry";
        if (isLikelyNonFood(itemName)) return "Household";
        String lower = itemName.toLowerCase(Locale.ROOT);
        if (containsAny(lower, Arrays.asList("milk", "curd", "dahi", "paneer", "butter", "cheese", "cream", "buttermilk", "chaas", "lassi", "ghee"))) {
            return "Dairy";
        }
        if (containsAny(lower, Arrays.asList("chicken", "mutton", "fish", "prawn", "egg", "keema", "tofu", "soya"))) {
            return "Protein";
        }
        if (containsAny(lower, Arrays.asList("spinach", "palak", "coriander", "dhaniya", "mint", "pudina", "methi", "curry leaf", "tomato", "onion", "potato", "aloo", "ginger", "garlic", "lemon", "chili", "chilli", "pepper", "carrot", "bean", "pea", "okra", "bhindi", "cabbage", "cauliflower", "cucumber", "apple", "banana", "mango", "orange", "grape", "papaya"))) {
            return "Produce";
        }
        if (containsAny(lower, Arrays.asList("rice", "atta", "wheat", "flour", "maida", "suji", "rava", "besan", "oats", "poha", "bread", "pav", "roti", "noodle", "pasta", "dal", "lentil", "rajma", "chana", "chole", "moong", "toor", "masoor", "urad"))) {
            return "Grains";
        }
        if (containsAny(lower, Arrays.asList("turmeric", "haldi", "cumin", "jeera", "masala", "mustard", "rai", "coriander powder", "chili powder", "salt", "pepper", "clove", "cardamom", "elaichi", "cinnamon", "hing"))) {
            return "Spices";
        }
        if (containsAny(lower, Arrays.asList("tea", "chai", "coffee", "juice", "soda", "water", "squash", "syrup"))) {
            return "Beverages";
        }
        if (containsAny(lower, Arrays.asList("biscuit", "cookie", "chips", "namkeen", "bhujia", "mixture", "chocolate", "makhana", "peanut", "almond", "cashew", "walnut", "raisin", "dates"))) {
            return "Snacks";
        }
        return "Pantry";
    }

    /** Suggests realistic default shelf life in days, or 0 for non food/unknown. */
    public static int suggestDefaultExpiryDays(@Nullable String itemName) {
        if (itemName == null || itemName.trim().isEmpty()) return 0;
        if (isLikelyNonFood(itemName)) return 0;
        String lower = itemName.toLowerCase(Locale.ROOT);
        if (containsAny(lower, Arrays.asList("spinach", "palak", "coriander", "dhaniya", "mint", "pudina", "methi", "curry leaf", "fish", "prawn", "chicken", "mutton", "keema"))) {
            return 3;
        }
        if (containsAny(lower, Arrays.asList("milk", "curd", "dahi", "paneer", "bread", "pav", "buttermilk", "chaas", "lassi", "tofu"))) {
            return 5;
        }
        if (containsAny(lower, Arrays.asList("tomato", "onion", "potato", "aloo", "banana", "apple", "orange", "lemon", "carrot", "cucumber", "okra", "bhindi", "cabbage", "cauliflower", "grape", "mango", "papaya", "ginger", "garlic"))) {
            return 7;
        }
        if (lower.contains("egg")) {
            return 14;
        }
        if (containsAny(lower, Arrays.asList("butter", "cheese", "cream", "yogurt"))) {
            return 21;
        }
        if (containsAny(lower, Arrays.asList("rice", "atta", "wheat", "flour", "dal", "lentil", "rajma", "chana", "moong", "toor", "oats", "poha", "suji", "besan", "oil", "ghee", "honey", "sugar", "salt", "spice", "masala", "haldi", "jeera", "tea", "coffee", "almond", "cashew", "walnut", "peanut"))) {
            return 90;
        }
        return 14;
    }

    /** Extracted receipt header/footer metadata for preview display. */
    public static final class ReceiptMeta {
        public final String storeName;
        public final String dateText;
        public final double grandTotal;
        public final int lineCount;

        public ReceiptMeta(@NonNull String storeName, @NonNull String dateText, double grandTotal, int lineCount) {
            this.storeName = storeName;
            this.dateText = dateText;
            this.grandTotal = grandTotal;
            this.lineCount = lineCount;
        }
    }

    @NonNull
    public static ReceiptMeta extractReceiptMeta(@Nullable String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ReceiptMeta("", "", 0.0, 0);
        }
        String[] lines = rawText.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        String lowerAll = rawText.toLowerCase(Locale.ROOT);
        String store = "";
        for (String s : KNOWN_STORES) {
            if (lowerAll.contains(s.toLowerCase(Locale.ROOT))) {
                store = s;
                break;
            }
        }
        String date = "";
        Matcher dm = DATE_PATTERN.matcher(rawText);
        if (dm.find()) {
            String foundDate = dm.group(1);
            if (foundDate != null) {
                date = foundDate;
            }
        }
        double total = 0.0;
        for (String rawLine : lines) {
            Matcher tm = TOTAL_LINE_PATTERN.matcher(rawLine);
            if (tm.find()) {
                double parsed = parseIndianAmount(tm.group(1));
                if (parsed > total && parsed < 500000.0) {
                    total = parsed;
                }
            }
        }
        return new ReceiptMeta(store, date, total, lines.length);
    }

    /** Classification for QR codes or barcodes pasted/scanned into the pantry dialog. */
    public enum PayloadType {
        BILL_TEXT,
        UPI_PAYMENT_QR,
        BARCODE_ONLY,
        INVOICE_URL_QR,
        JSON_LIST
    }

    public static final class PayloadClassification {
        public final PayloadType type;
        public final String extractedDetail;

        public PayloadClassification(@NonNull PayloadType type, @NonNull String extractedDetail) {
            this.type = type;
            this.extractedDetail = extractedDetail;
        }
    }

    @NonNull
    public static PayloadClassification classifyPayload(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new PayloadClassification(PayloadType.BILL_TEXT, "");
        }
        String trimmed = raw.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("upi://")) {
            return new PayloadClassification(PayloadType.UPI_PAYMENT_QR, trimmed);
        }
        if (BARCODE_ONLY_PATTERN.matcher(trimmed).matches()) {
            return new PayloadClassification(PayloadType.BARCODE_ONLY, trimmed);
        }
        if ((trimmed.startsWith("{") && trimmed.endsWith("}"))
                || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return new PayloadClassification(PayloadType.JSON_LIST, trimmed);
        }
        Matcher urlMatcher = URL_PATTERN.matcher(trimmed);
        if (urlMatcher.find() && trimmed.length() < 350 && !trimmed.contains("\n")) {
            return new PayloadClassification(PayloadType.INVOICE_URL_QR, urlMatcher.group());
        }
        return new PayloadClassification(PayloadType.BILL_TEXT, trimmed);
    }

    /** True when recognized text looks too short, garbled, or unreadable for confident parsing. */
    public static boolean isWeakOcrText(@Nullable String rawText, int parsedItemCount) {
        if (rawText == null || rawText.trim().length() < 6) return true;
        if (parsedItemCount == 0) return true;
        int alphaNum = 0;
        int total = rawText.length();
        for (int i = 0; i < total; i++) {
            char ch = rawText.charAt(i);
            if (Character.isLetterOrDigit(ch)) alphaNum++;
        }
        return total > 0 && ((alphaNum * 100) / total) < 35;
    }

    static double parseIndianAmount(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0.0;
        String clean = raw.replace(",", "").trim();
        try {
            return Double.parseDouble(clean);
        } catch (NumberFormatException ignored) {
            return 0.0;
        }
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static Map<String, String> buildAliasMap() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("dhaniya", "Coriander");
        m.put("kothimbir", "Coriander");
        m.put("pudina", "Mint");
        m.put("palak", "Spinach");
        m.put("aloo", "Potato");
        m.put("batata", "Potato");
        m.put("pyaz", "Onion");
        m.put("pyaaz", "Onion");
        m.put("kanda", "Onion");
        m.put("tamatar", "Tomato");
        m.put("doodh", "Milk");
        m.put("dahi", "Curd");
        m.put("atta", "Whole Wheat Flour");
        m.put("chawal", "Rice");
        m.put("adrak", "Ginger");
        m.put("lahsun", "Garlic");
        m.put("nimbu", "Lemon");
        m.put("mirch", "Green Chili");
        m.put("hari mirch", "Green Chili");
        m.put("bhindi", "Okra");
        m.put("gobhi", "Cauliflower");
        m.put("patta gobhi", "Cabbage");
        m.put("haldi", "Turmeric");
        m.put("jeera", "Cumin");
        return Collections.unmodifiableMap(m);
    }
}
