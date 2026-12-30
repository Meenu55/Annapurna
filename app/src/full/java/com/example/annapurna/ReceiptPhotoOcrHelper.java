// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.net.Uri;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * Fully offline receipt and bill photo OCR helper backed by bundled ML Kit
 * Text Recognition. Applies EXIF auto rotation, OOM safe downsampling up to
 * 2048 px, high contrast grayscale preprocessing, spatial row reconstruction
 * for two column receipts, and a multi pass fallback on the original rotated
 * image when the enhanced pass returns weak text.
 */
@SuppressLint("ExifInterface") // API 24+ InputStream overload; avoids adding new AndroidX dependency
public final class ReceiptPhotoOcrHelper {

    private static final int MAX_DIMENSION_PX = 2048;
    private static final int MIN_DIMENSION_PX = 80;

    /** Diagnostic metadata returned alongside recognized receipt text. */
    public static final class OcrScanResult {
        public final String text;
        public final int lineCount;
        public final int rotationApplied;
        public final boolean usedFallbackPass;
        public final Bitmap previewBitmap;

        public OcrScanResult(
                String text,
                int lineCount,
                int rotationApplied,
                boolean usedFallbackPass,
                Bitmap previewBitmap) {
            this.text = text != null ? text : "";
            this.lineCount = lineCount;
            this.rotationApplied = rotationApplied;
            this.usedFallbackPass = usedFallbackPass;
            this.previewBitmap = previewBitmap;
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

    /** Loads, rotates, enhances, and recognizes text from a receipt image Uri off the main thread. */
    public static void recognizeTextFromUri(
            Context context, Uri imageUri, Executor executor, Callback callback) {
        if (context == null || imageUri == null || callback == null) return;
        Context appCtx = context.getApplicationContext();
        executor.execute(() -> {
            Bitmap original = null;
            Bitmap rotated = null;
            Bitmap enhanced = null;
            try {
                int rotationDegrees = readExifRotationDegrees(appCtx, imageUri);
                original = decodeDownsampledBitmap(appCtx, imageUri, MAX_DIMENSION_PX);
                if (original == null) {
                    callback.onError(new IllegalStateException("Could not decode image"));
                    return;
                }
                if (original.getWidth() < MIN_DIMENSION_PX || original.getHeight() < MIN_DIMENSION_PX) {
                    original.recycle();
                    original = null;
                    callback.onError(new IllegalArgumentException("Image resolution too small for receipt OCR"));
                    return;
                }

                rotated = rotateBitmapIfNeeded(original, rotationDegrees);
                if (rotated != original) {
                    original.recycle();
                }
                original = null;

                enhanced = applyAdaptiveContrastFilter(rotated);
                Bitmap previewThumb = createPreviewThumbnail(rotated, 360);

                final Bitmap enhancedRef = enhanced;
                final Bitmap rotatedRef = rotated;
                final int appliedRotation = rotationDegrees;
                enhanced = null;
                rotated = null;

                TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
                runPass(recognizer, enhancedRef, false, appliedRotation, rotatedRef, previewThumb, callback);
            } catch (OutOfMemoryError oom) {
                AppLog.warn("ReceiptOcr", "OOM while preparing receipt image, retrying smaller", oom);
                safeRecycle(original);
                safeRecycle(rotated);
                safeRecycle(enhanced);
                trySmallRetry(appCtx, imageUri, callback);
            } catch (Exception e) {
                AppLog.warn("ReceiptOcr", "Failed preparing receipt image for OCR", e);
                safeRecycle(original);
                safeRecycle(rotated);
                safeRecycle(enhanced);
                callback.onError(e);
            }
        });
    }

    private static void runPass(
            TextRecognizer recognizer,
            Bitmap bitmap,
            boolean isFallback,
            int rotationApplied,
            Bitmap fallbackBitmap,
            Bitmap previewThumb,
            Callback callback) {
        InputImage inputImage = InputImage.fromBitmap(bitmap, 0);
        recognizer.process(inputImage)
                .addOnSuccessListener(result -> {
                    String reconstructed = reconstructTextFromMlKit(result);
                    int lineCount = countLines(result);
                    int parsedCount = BillTextParserUtil.parseBillText(reconstructed).size();

                    if (!isFallback && fallbackBitmap != null
                            && ReceiptOcrEnhancerUtil.isWeakOcrText(reconstructed, parsedCount)) {
                        safeRecycle(bitmap);
                        runPass(recognizer, fallbackBitmap, true, rotationApplied, null, previewThumb, callback);
                        return;
                    }

                    safeRecycle(bitmap);
                    safeRecycle(fallbackBitmap);
                    recognizer.close();
                    callback.onScanCompleted(new OcrScanResult(
                            reconstructed, lineCount, rotationApplied, isFallback, previewThumb));
                })
                .addOnFailureListener(err -> {
                    AppLog.warn("ReceiptOcr", "ML Kit text recognition failed (fallback=" + isFallback + ")", err);
                    safeRecycle(bitmap);
                    if (!isFallback && fallbackBitmap != null) {
                        runPass(recognizer, fallbackBitmap, true, rotationApplied, null, previewThumb, callback);
                        return;
                    }
                    safeRecycle(fallbackBitmap);
                    safeRecycle(previewThumb);
                    recognizer.close();
                    callback.onError(err);
                });
    }

    private static void trySmallRetry(Context context, Uri uri, Callback callback) {
        Bitmap small = null;
        try {
            small = decodeDownsampledBitmap(context, uri, 1024);
            if (small == null) {
                callback.onError(new IllegalStateException("Could not decode image"));
                return;
            }
            Bitmap preview = createPreviewThumbnail(small, 320);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            runPass(recognizer, small, true, 0, null, preview, callback);
            small = null;
        } catch (Exception e) {
            safeRecycle(small);
            callback.onError(e);
        }
    }

    private static String reconstructTextFromMlKit(Text result) {
        if (result == null) return "";
        List<ReceiptOcrEnhancerUtil.PositionedLine> positioned = new ArrayList<>();
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                Rect box = line.getBoundingBox();
                String txt = line.getText();
                if (box != null && txt != null && !txt.trim().isEmpty()) {
                    positioned.add(new ReceiptOcrEnhancerUtil.PositionedLine(
                            txt, box.left, box.top, box.right, box.bottom));
                }
            }
        }
        String spatial = ReceiptOcrEnhancerUtil.reconstructSpatialRows(positioned);
        if (!spatial.isEmpty()) {
            return spatial;
        }
        return result.getText() != null ? result.getText() : "";
    }

    private static int countLines(Text result) {
        if (result == null) return 0;
        int count = 0;
        for (Text.TextBlock block : result.getTextBlocks()) {
            count += block.getLines().size();
        }
        return count;
    }

    private static int readExifRotationDegrees(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return 0;
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (Exception ignored) {
            return 0;
        }
    }

    private static Bitmap rotateBitmapIfNeeded(Bitmap source, int degrees) {
        if (degrees == 0) return source;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    private static Bitmap decodeDownsampledBitmap(Context context, Uri uri, int maxDim) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        int sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sampleSize;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    static int computeInSampleSize(int width, int height, int maxDim) {
        int sample = 1;
        int longest = Math.max(width, height);
        while (longest / sample > maxDim) {
            sample *= 2;
        }
        return sample;
    }

    private static Bitmap applyAdaptiveContrastFilter(Bitmap source) {
        Bitmap out = Bitmap.createBitmap(
                source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        ColorMatrix base = RecipeCraftMediaAndDiffUtil.createScanContrastColorMatrix();
        paint.setColorFilter(new ColorMatrixColorFilter(base));
        canvas.drawBitmap(source, 0f, 0f, paint);
        return out;
    }

    private static Bitmap createPreviewThumbnail(Bitmap source, int maxEdge) {
        int w = source.getWidth();
        int h = source.getHeight();
        int longest = Math.max(w, h);
        if (longest <= maxEdge) {
            return source.copy(Bitmap.Config.RGB_565, false);
        }
        float scale = maxEdge / (float) longest;
        int tw = Math.max(1, Math.round(w * scale));
        int th = Math.max(1, Math.round(h * scale));
        return Bitmap.createScaledBitmap(source, tw, th, true);
    }

    private static void safeRecycle(Bitmap bmp) {
        if (bmp != null && !bmp.isRecycled()) {
            bmp.recycle();
        }
    }
}
