// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.List;

/**
 * Bridges raw OCR text copied, scanned, or shared from screenshots, paper
 * supermarket bills, or QR payloads directly into
 * {@link WebRecipeParserUtil.ParsedWebRecipe} or
 * {@link BillTextParserUtil.ParsedBillItem} lists.
 */
public final class OcrImportHelper {

    public static final class ReceiptImportResult {
        public final ReceiptOcrEnhancerUtil.PayloadClassification payload;
        public final ReceiptOcrEnhancerUtil.ReceiptMeta meta;
        public final List<BillTextParserUtil.ParsedBillItem> items;
        public final boolean weakQuality;

        public ReceiptImportResult(
                ReceiptOcrEnhancerUtil.PayloadClassification payload,
                ReceiptOcrEnhancerUtil.ReceiptMeta meta,
                List<BillTextParserUtil.ParsedBillItem> items,
                boolean weakQuality) {
            this.payload = payload;
            this.meta = meta;
            this.items = items;
            this.weakQuality = weakQuality;
        }
    }

    private OcrImportHelper() {
    }

    public static WebRecipeParserUtil.ParsedWebRecipe toParsedRecipe(String rawOcrText) {
        OcrTextExtractorUtil.ParsedOcrRecipe ocr = OcrTextExtractorUtil.parseScannedText(rawOcrText);
        WebRecipeParserUtil.ParsedWebRecipe parsed = new WebRecipeParserUtil.ParsedWebRecipe();
        parsed.name = ocr.getTitle();
        parsed.ingredients = ocr.getJoinedIngredients();
        parsed.instructions = ocr.getJoinedInstructions();
        parsed.hasRichDetails = !parsed.ingredients.isEmpty() || !parsed.instructions.isEmpty();

        VideoSignalExtractor.MacroSignals macros =
                VideoSignalExtractor.extractMacrosFromText(rawOcrText, 2, "ocr_screenshot");
        if (macros.hasAnyMacro()) {
            parsed.calories = macros.calories;
            parsed.protein = macros.protein;
            parsed.carbs = macros.carbs;
            parsed.fats = macros.fats;
            parsed.fiber = macros.fiber;
            parsed.sodium = macros.sodium;
            parsed.nutritionSource = "ocr_screenshot";
        }
        return parsed;
    }

    public static List<BillTextParserUtil.ParsedBillItem> toBillItems(String rawOcrBillText) {
        return BillTextParserUtil.parseBillText(rawOcrBillText);
    }

    public static ReceiptImportResult parseReceiptOrPayload(String rawInput) {
        ReceiptOcrEnhancerUtil.PayloadClassification cls =
                ReceiptOcrEnhancerUtil.classifyPayload(rawInput);
        ReceiptOcrEnhancerUtil.ReceiptMeta meta =
                ReceiptOcrEnhancerUtil.extractReceiptMeta(rawInput);
        List<BillTextParserUtil.ParsedBillItem> items =
                BillTextParserUtil.parseBillText(rawInput);
        boolean weak = cls.type == ReceiptOcrEnhancerUtil.PayloadType.BILL_TEXT
                && ReceiptOcrEnhancerUtil.isWeakOcrText(rawInput, items.size());
        return new ReceiptImportResult(cls, meta, items, weak);
    }
}
