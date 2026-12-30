// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.net.Uri;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracker free FOSS stub used when building with {@code -Pfoss=true}.
 * Photo and PDF OCR require bundled ML Kit binaries excluded from F-Droid builds;
 * callers gracefully keep manual and plain text bill import fully functional.
 */
public final class ReceiptPhotoOcrHelper {

    public static final class ScanOptions {
        public final int extraRotationDegrees;
        public final ReceiptImageProcessorUtil.ContrastPreset contrastPreset;
        public final boolean removeShadows;
        public final RectF cropRect;
        public final AtomicBoolean cancelled;

        public ScanOptions() {
            this(0, ReceiptImageProcessorUtil.ContrastPreset.MEDIUM, false, null, null);
        }

        public ScanOptions(
                int extraRotationDegrees,
                ReceiptImageProcessorUtil.ContrastPreset contrastPreset,
                boolean removeShadows,
                RectF cropRect,
                AtomicBoolean cancelled) {
            this.extraRotationDegrees = extraRotationDegrees;
            this.contrastPreset = contrastPreset != null
                    ? contrastPreset : ReceiptImageProcessorUtil.ContrastPreset.MEDIUM;
            this.removeShadows = removeShadows;
            this.cropRect = cropRect;
            this.cancelled = cancelled;
        }
    }

    public static final class OcrScanResult {
        public final String text;
        public final int lineCount;
        public final int rotationApplied;
        public final boolean usedFallbackPass;
        public final Bitmap previewBitmap;
        public final String previewFilePath;
        public final ReceiptImageProcessorUtil.ImageQualityReport qualityReport;
        public final double tiltDegrees;
        public final int pagesProcessed;

        public OcrScanResult(
                String text,
                int lineCount,
                int rotationApplied,
                boolean usedFallbackPass,
                Bitmap previewBitmap) {
            this(text, lineCount, rotationApplied, usedFallbackPass, previewBitmap, null, null, 0.0, 1);
        }

        public OcrScanResult(
                String text,
                int lineCount,
                int rotationApplied,
                boolean usedFallbackPass,
                Bitmap previewBitmap,
                String previewFilePath,
                ReceiptImageProcessorUtil.ImageQualityReport qualityReport,
                double tiltDegrees,
                int pagesProcessed) {
            this.text = text != null ? text : "";
            this.lineCount = lineCount;
            this.rotationApplied = rotationApplied;
            this.usedFallbackPass = usedFallbackPass;
            this.previewBitmap = previewBitmap;
            this.previewFilePath = previewFilePath;
            this.qualityReport = qualityReport;
            this.tiltDegrees = tiltDegrees;
            this.pagesProcessed = Math.max(1, pagesProcessed);
        }
    }

    public interface Callback {
        void onTextRecognized(String rawText);
        void onError(Exception error);

        default void onScanCompleted(OcrScanResult result) {
            onTextRecognized(result != null ? result.text : "");
        }
    }

    private ReceiptPhotoOcrHelper() {
    }

    public static void recognizeTextFromUri(
            Context context, Uri imageUri, Executor executor, Callback callback) {
        recognizeTextFromUri(context, imageUri, new ScanOptions(), executor, callback);
    }

    public static void recognizeTextFromUri(
            Context context,
            Uri imageUri,
            ScanOptions options,
            Executor executor,
            Callback callback) {
        if (callback == null) return;
        callback.onError(new UnsupportedOperationException(
                "Receipt photo OCR is disabled in the tracker free FOSS build. Use Paste bill text instead."));
    }

    public static void recognizePdfFromUri(
            Context context,
            Uri pdfUri,
            ScanOptions options,
            Executor executor,
            Callback callback) {
        if (callback == null) return;
        callback.onError(new UnsupportedOperationException(
                "PDF invoice OCR is disabled in the tracker free FOSS build. Use Paste bill text instead."));
    }

    static int computeInSampleSize(int width, int height, int maxDim) {
        int sample = 1;
        int longest = Math.max(width, height);
        while (longest / sample > maxDim) {
            sample *= 2;
        }
        return sample;
    }
}
