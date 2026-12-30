// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ReceiptScannerOverhaulTest {

    @Test
    public void reconstructsTwoColumnReceiptRowsLeftToRight() {
        List<ReceiptOcrEnhancerUtil.PositionedLine> lines = Arrays.asList(
                new ReceiptOcrEnhancerUtil.PositionedLine("₹66.00", 420, 102, 520, 130),
                new ReceiptOcrEnhancerUtil.PositionedLine("Amul Milk 500ml", 20, 100, 260, 132),
                new ReceiptOcrEnhancerUtil.PositionedLine("140.00", 430, 162, 520, 190),
                new ReceiptOcrEnhancerUtil.PositionedLine("Basmati Rice 1kg", 22, 160, 280, 192)
        );
        String rebuilt = ReceiptOcrEnhancerUtil.reconstructSpatialRows(lines);
        assertEquals("Amul Milk 500ml ₹66.00\nBasmati Rice 1kg 140.00", rebuilt);
    }

    @Test
    public void fixesThermalOcrConfusablesAndStripsBarcodes() {
        assertEquals("Paneer 200g Rs 90", ReceiptOcrEnhancerUtil.fixOcrConfusables("Paneer 20Og R5. 90"));
        assertEquals("Milk 1 kg", ReceiptOcrEnhancerUtil.fixOcrConfusables("Milk lkg"));
        assertEquals("Sugar 1 kg 45.00", ReceiptOcrEnhancerUtil.stripLeadingBarcodeOrSku("8901030865432 Sugar 1 kg 45.00"));
        assertEquals("Salt 1 kg", ReceiptOcrEnhancerUtil.stripLeadingBarcodeOrSku("SKU-AB12 Salt 1 kg"));
    }

    @Test
    public void classifiesQrUpiBarcodeUrlAndJsonPayloads() {
        assertEquals(ReceiptOcrEnhancerUtil.PayloadType.UPI_PAYMENT_QR,
                ReceiptOcrEnhancerUtil.classifyPayload("upi://pay?pa=shop@upi&pn=DMart&am=450").type);
        assertEquals(ReceiptOcrEnhancerUtil.PayloadType.BARCODE_ONLY,
                ReceiptOcrEnhancerUtil.classifyPayload("8901030865432").type);
        assertEquals(ReceiptOcrEnhancerUtil.PayloadType.INVOICE_URL_QR,
                ReceiptOcrEnhancerUtil.classifyPayload("https://receipts.example.com/inv/12345").type);
        assertEquals(ReceiptOcrEnhancerUtil.PayloadType.JSON_LIST,
                ReceiptOcrEnhancerUtil.classifyPayload("{\"items\":[{\"name\":\"Milk\",\"qty\":\"1 l\"}]}").type);
        assertEquals(ReceiptOcrEnhancerUtil.PayloadType.BILL_TEXT,
                ReceiptOcrEnhancerUtil.classifyPayload("Amul Milk 500ml 33.00\nPaneer 200g 90.00").type);
    }

    @Test
    public void parsesWrappedLinesMergesDuplicatesAndFlagsNonFood() {
        String bill = "DMart Tax Invoice\n"
                + "29/12/2026\n"
                + "8901030865432 Amul Milk 500ml ₹33.00\n"
                + "Amul Milk 500ml ₹33.00\n"
                + "Organic Whole Wheat\n"
                + "Atta 5 kg 260.00\n"
                + "Dhaniya 1 bunch (Fresh) 20.00\n"
                + "Surf Excel Detergent 1 kg 145.00\n"
                + "Eggs pack of 12 84.00\n"
                + "Save ₹50\n"
                + "Grand Total: ₹575.00\n"
                + "Loyalty points: 12\n";

        OcrImportHelper.ReceiptImportResult res = OcrImportHelper.parseReceiptOrPayload(bill);
        assertEquals("DMart", res.meta.storeName);
        assertEquals("29/12/2026", res.meta.dateText);
        assertEquals(575.0, res.meta.grandTotal, 0.01);
        assertFalse(res.weakQuality);

        List<BillTextParserUtil.ParsedBillItem> items = res.items;
        assertEquals(5, items.size());

        // Duplicate Amul Milk merged cleanly
        assertEquals("Amul Milk", items.get(0).name);
        assertEquals("2x 500ml", items.get(0).quantity);
        assertEquals(2, items.get(0).mergedCount);
        assertEquals("Dairy", items.get(0).category);
        assertEquals(5, items.get(0).suggestedExpiryDays);
        assertFalse(items.get(0).nonFood);

        // Wrapped line merged cleanly
        assertEquals("Organic Whole Wheat Atta", items.get(1).name);
        assertEquals("5 kg", items.get(1).quantity);
        assertEquals("Grains", items.get(1).category);

        // Alias canonicalization + promo stripped + leafy expiry
        assertEquals("Coriander", items.get(2).name);
        assertEquals(3, items.get(2).suggestedExpiryDays);

        // Non food auto flagged
        assertTrue(items.get(3).nonFood);
        assertEquals("Household", items.get(3).category);
        assertEquals(0, items.get(3).suggestedExpiryDays);

        // Pack of 12 + egg expiry
        assertEquals("Eggs", items.get(4).name);
        assertEquals("pack of 12", items.get(4).quantity);
        assertEquals(14, items.get(4).suggestedExpiryDays);

        // Inline update helper
        BillTextParserUtil.ParsedBillItem edited = items.get(0).withUpdates("Toned Milk", "1 l", 4);
        assertEquals("Toned Milk", edited.name);
        assertEquals("1 l", edited.quantity);
        assertEquals(4, edited.suggestedExpiryDays);
    }

    @Test
    public void parsesJsonReceiptAndDetectsWeakOcr() {
        String json = "{\"items\":[{\"name\":\"Toor Dal\",\"qty\":\"1 kg\"},{\"name\":\"Ghee\",\"qty\":\"500 ml\"}]}";
        List<BillTextParserUtil.ParsedBillItem> items = BillTextParserUtil.parseBillText(json);
        assertEquals(2, items.size());
        assertEquals("Toor Dal", items.get(0).name);
        assertEquals("1 kg", items.get(0).quantity);
        assertEquals("Ghee", items.get(1).name);

        assertTrue(ReceiptOcrEnhancerUtil.isWeakOcrText("/// --- ...", 0));
        assertTrue(ReceiptOcrEnhancerUtil.isWeakOcrText("ab", 1));
        assertFalse(ReceiptOcrEnhancerUtil.isWeakOcrText("Amul Milk 500ml 33.00", 1));

        List<BillTextParserUtil.ParsedBillItem> separate =
                BillTextParserUtil.parseBillText("Tomatoes\nPaneer 200g ₹90.00");
        assertEquals(2, separate.size());
        assertEquals("Tomatoes", separate.get(0).name);
        assertEquals("Paneer", separate.get(1).name);
    }

    @Test
    public void downsampleScalesUpTo2048Safely() {
        assertEquals(1, ReceiptPhotoOcrHelper.computeInSampleSize(1800, 1200, 2048));
        assertEquals(2, ReceiptPhotoOcrHelper.computeInSampleSize(4000, 3000, 2048));
        assertEquals(4, ReceiptPhotoOcrHelper.computeInSampleSize(8000, 6000, 2048));
    }
}
