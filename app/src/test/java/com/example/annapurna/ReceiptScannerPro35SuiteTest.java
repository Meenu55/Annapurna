// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RectF;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ReceiptScannerPro35SuiteTest {

    private String loadFixture(String filename) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("fixtures/" + filename)) {
            assertNotNull("Missing fixture: " + filename, in);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            return sb.toString();
        }
    }

    @Test
    public void imageProcessorRotateCropShadowQualityAndTilt() {
        Bitmap bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.WHITE);

        Bitmap rotated = ReceiptImageProcessorUtil.rotateDegrees(bmp, 90);
        assertEquals(80, rotated.getWidth());
        assertEquals(120, rotated.getHeight());

        Bitmap cropped = ReceiptImageProcessorUtil.cropNormalized(bmp, new RectF(0.1f, 0.1f, 0.9f, 0.9f));
        assertTrue(cropped.getWidth() < bmp.getWidth());
        assertTrue(cropped.getHeight() < bmp.getHeight());

        ReceiptImageProcessorUtil.ImageQualityReport blank = ReceiptImageProcessorUtil.analyzeQuality(bmp);
        assertEquals(ReceiptImageProcessorUtil.ExposureStatus.FLAT_BLANK, blank.exposure);

        Bitmap dark = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                dark.setPixel(x, y, (x + y) % 2 == 0 ? Color.rgb(10, 10, 10) : Color.rgb(40, 40, 40));
            }
        }
        ReceiptImageProcessorUtil.ImageQualityReport darkReport = ReceiptImageProcessorUtil.analyzeQuality(dark);
        assertEquals(ReceiptImageProcessorUtil.ExposureStatus.TOO_DARK, darkReport.exposure);

        Bitmap lifted = ReceiptImageProcessorUtil.removeShadows(dark);
        assertEquals(64, lifted.getWidth());

        assertNotNull(ReceiptImageProcessorUtil.createContrastMatrix(ReceiptImageProcessorUtil.ContrastPreset.HIGH));

        double angle = ReceiptImageProcessorUtil.computeAngleDegrees(0f, 0f, 100f, 10f);
        assertTrue(angle > 5.0 && angle < 6.0);
        double median = ReceiptImageProcessorUtil.estimateMedianTiltDegrees(
                Arrays.asList(new double[]{2.0}, new double[]{9.0}, new double[]{14.0}));
        assertEquals(9.0, median, 0.01);
    }

    @Test
    public void parsesAllFiveSyntheticReceiptFixturesCleanly() throws Exception {
        String dmart = loadFixture("receipt_dmart_thermal_wrap.txt");
        assertEquals(ReceiptAdvancedParserUtil.StoreTemplate.DMART,
                ReceiptAdvancedParserUtil.detectStoreTemplate(dmart));
        List<BillTextParserUtil.ParsedBillItem> dmartItems =
                BillTextParserUtil.parseBillText(dmart, true, Collections.emptyMap());
        assertTrue(dmartItems.size() >= 3);
        assertFalse(dmartItems.get(0).name.toLowerCase().contains("aashirvaad"));

        String blinkit = loadFixture("receipt_blinkit_email.txt");
        assertEquals(ReceiptAdvancedParserUtil.StoreTemplate.BLINKIT,
                ReceiptAdvancedParserUtil.detectStoreTemplate(blinkit));
        List<BillTextParserUtil.ParsedBillItem> blinkitItems = BillTextParserUtil.parseBillText(blinkit);
        assertEquals(3, blinkitItems.size());
        List<String> split = ReceiptAdvancedParserUtil.suggestComboSplit("Dal + Rice Combo");
        assertEquals(2, split.size());
        assertEquals("Dal", split.get(0));
        assertEquals("Rice", split.get(1));

        String zepto = loadFixture("receipt_zepto_summary.txt");
        assertEquals(ReceiptAdvancedParserUtil.StoreTemplate.ZEPTO,
                ReceiptAdvancedParserUtil.detectStoreTemplate(zepto));
        List<BillTextParserUtil.ParsedBillItem> zeptoItems = BillTextParserUtil.parseBillText(zepto);
        assertEquals(2, zeptoItems.size());

        String weigh = loadFixture("receipt_weighing_sticker.txt");
        List<BillTextParserUtil.ParsedBillItem> weighItems = BillTextParserUtil.parseBillText(weigh);
        assertEquals(2, weighItems.size());
        assertEquals("0.845 kg", weighItems.get(0).quantity);
        assertEquals(33.80, weighItems.get(0).price, 0.01);

        String devanagari = loadFixture("receipt_devanagari_digits.txt");
        List<BillTextParserUtil.ParsedBillItem> devItems = BillTextParserUtil.parseBillText(devanagari);
        assertEquals(2, devItems.size());
        assertEquals("500ml", devItems.get(0).quantity);
        assertEquals(33.0, devItems.get(0).price, 0.01);
    }

    @Test
    public void packageExpiryMathBrandStrippingNormalizationAndConfidence() {
        assertEquals("1234567890", ReceiptAdvancedParserUtil.normalizeRegionalDigits("१२३४५६७८९०"));
        assertEquals("123", ReceiptAdvancedParserUtil.normalizeRegionalDigits("૧૨૩"));
        assertEquals("Atta", ReceiptAdvancedParserUtil.stripBrandNoise("Aashirvaad Shudh Chakki Atta"));
        assertEquals("1 kg (2x 500g)", ReceiptAdvancedParserUtil.normalizeWeightOrCount("2x 500g"));
        assertEquals("1 l (2x 500ml)", ReceiptAdvancedParserUtil.normalizeWeightOrCount("2x 500ml"));

        long now = PantryExpiryUtil.startOfDayMillis(System.currentTimeMillis());
        Long expDmy = ReceiptAdvancedParserUtil.extractPackageExpiryMillis("EXP: 15/06/2027", now);
        assertNotNull(expDmy);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(expDmy);
        assertEquals(2027, cal.get(Calendar.YEAR));
        assertEquals(Calendar.JUNE, cal.get(Calendar.MONTH));
        assertEquals(15, cal.get(Calendar.DAY_OF_MONTH));

        Long expText = ReceiptAdvancedParserUtil.extractPackageExpiryMillis("BB 12 JAN 27", now);
        assertNotNull(expText);

        Long expOffset = ReceiptAdvancedParserUtil.extractPackageExpiryMillis(
                "PKD 01/01/2027 BEST BEFORE 6 MONTHS", now);
        assertNotNull(expOffset);
        cal.setTimeInMillis(expOffset);
        assertEquals(Calendar.JULY, cal.get(Calendar.MONTH));

        assertTrue(ReceiptAdvancedParserUtil.isSuspiciousPrice("Amul Milk", 3300.0));
        assertFalse(ReceiptAdvancedParserUtil.isSuspiciousPrice("Amul Milk", 66.0));

        BillTextParserUtil.ParsedBillItem badPrice =
                new BillTextParserUtil.ParsedBillItem("Milk", "500ml", "Dairy", 5, false, 1, 3300.0);
        assertEquals(ReceiptAdvancedParserUtil.ConfidenceLevel.LOW,
                ReceiptAdvancedParserUtil.scoreItemConfidence(badPrice));

        ReceiptAdvancedParserUtil.TableColumnAnchors anchors =
                ReceiptAdvancedParserUtil.detectTableColumnAnchors(Arrays.asList(
                        new ReceiptOcrEnhancerUtil.PositionedLine("Qty", 200, 10, 240, 30),
                        new ReceiptOcrEnhancerUtil.PositionedLine("Amount", 420, 10, 500, 30)
                ));
        assertTrue(anchors.found);
        assertEquals(200, anchors.qtyX);
        assertEquals(420, anchors.amountX);
    }

    @Test
    public void persistenceStoresStitchingAndGroceryMatching() {
        Context ctx = RuntimeEnvironment.getApplication();

        ReceiptAdvancedParserUtil.saveLearnedAlias(ctx, "KANDA", "Onion");
        Map<String, String> aliases = ReceiptAdvancedParserUtil.loadLearnedAliases(ctx);
        assertEquals("Onion", ReceiptAdvancedParserUtil.applyLearnedAliases(aliases, "kanda"));

        ReceiptAdvancedParserUtil.saveCategoryShelfLifeDays(ctx, "Dairy", 3);
        assertEquals(Integer.valueOf(3),
                ReceiptAdvancedParserUtil.loadAllCategoryShelfLifeDays(ctx).get("Dairy"));

        for (int i = 0; i < 12; i++) {
            ReceiptAdvancedParserUtil.saveScanHistoryEntry(ctx,
                    new ReceiptAdvancedParserUtil.ScanHistoryEntry("2026-12-30", "DMart #" + i, i + 1, 100.0 * i));
        }
        List<ReceiptAdvancedParserUtil.ScanHistoryEntry> history =
                ReceiptAdvancedParserUtil.loadScanHistory(ctx);
        assertEquals(10, history.size());

        List<BillTextParserUtil.ParsedBillItem> merged =
                ReceiptAdvancedParserUtil.mergeMultiPhotoBillItems(
                        Collections.singletonList(new BillTextParserUtil.ParsedBillItem("Milk", "500ml")),
                        Collections.singletonList(new BillTextParserUtil.ParsedBillItem("Milk", "500ml")));
        assertEquals(1, merged.size());
        assertEquals("2x 500ml", merged.get(0).quantity);

        GroceryItemEntity g1 = new GroceryItemEntity("Amul Milk (1 L)", "Manual");
        GroceryItemEntity g2 = new GroceryItemEntity("Bread", "Manual");
        g2.setPurchased(true);
        List<GroceryItemEntity> matched =
                ReceiptAdvancedParserUtil.findMatchingUnpurchasedGroceryItems(
                        Arrays.asList(g1, g2),
                        Collections.singletonList(new BillTextParserUtil.ParsedBillItem("Milk", "500ml")));
        assertEquals(1, matched.size());
        assertEquals("Amul Milk (1 L)", matched.get(0).getName());

        ReceiptCropOverlayView cropView = new ReceiptCropOverlayView(ctx);
        RectF r = cropView.getNormalizedCropRect();
        assertTrue(r.right > r.left && r.bottom > r.top);
        cropView.resetCrop();
    }
}
