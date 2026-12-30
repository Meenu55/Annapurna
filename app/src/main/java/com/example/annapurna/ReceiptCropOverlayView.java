// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Interactive draggable crop rectangle overlay (#1) drawn over a receipt
 * preview bitmap so users can exclude table borders, fingers, or QR footers
 * before running offline OCR. Zero allocations inside {@link #onDraw(Canvas)}.
 */
public class ReceiptCropOverlayView extends View {

    private static final int EDGE_NONE = 0;
    private static final int EDGE_LEFT = 1;
    private static final int EDGE_TOP = 2;
    private static final int EDGE_RIGHT = 4;
    private static final int EDGE_BOTTOM = 8;

    private final Paint dimPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF normCrop = new RectF(0.05f, 0.05f, 0.95f, 0.95f);
    private final RectF drawRect = new RectF();

    private float touchSlopPx;
    private float handleRadiusPx;
    private int activeEdges = EDGE_NONE;

    public ReceiptCropOverlayView(Context context) {
        super(context);
        init(context);
    }

    public ReceiptCropOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ReceiptCropOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        touchSlopPx = dpToPx(28f);
        handleRadiusPx = dpToPx(8f);
        dimPaint.setColor(0x66000000);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dpToPx(2.5f));
        borderPaint.setColor(0xFFFFFFFF);
        handlePaint.setStyle(Paint.Style.FILL);
        handlePaint.setColor(0xFFFF8C42);
    }

    @NonNull
    public RectF getNormalizedCropRect() {
        return new RectF(normCrop);
    }

    public void resetCrop() {
        normCrop.set(0.05f, 0.05f, 0.95f, 0.95f);
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        drawRect.set(normCrop.left * w, normCrop.top * h, normCrop.right * w, normCrop.bottom * h);

        canvas.drawRect(0f, 0f, w, drawRect.top, dimPaint);
        canvas.drawRect(0f, drawRect.bottom, w, h, dimPaint);
        canvas.drawRect(0f, drawRect.top, drawRect.left, drawRect.bottom, dimPaint);
        canvas.drawRect(drawRect.right, drawRect.top, w, drawRect.bottom, dimPaint);
        canvas.drawRect(drawRect, borderPaint);

        canvas.drawCircle(drawRect.left, drawRect.top, handleRadiusPx, handlePaint);
        canvas.drawCircle(drawRect.right, drawRect.top, handleRadiusPx, handlePaint);
        canvas.drawCircle(drawRect.left, drawRect.bottom, handleRadiusPx, handlePaint);
        canvas.drawCircle(drawRect.right, drawRect.bottom, handleRadiusPx, handlePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return false;
        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                float left = normCrop.left * w;
                float right = normCrop.right * w;
                float top = normCrop.top * h;
                float bottom = normCrop.bottom * h;
                activeEdges = EDGE_NONE;
                if (Math.abs(x - left) <= touchSlopPx) activeEdges |= EDGE_LEFT;
                if (Math.abs(x - right) <= touchSlopPx) activeEdges |= EDGE_RIGHT;
                if (Math.abs(y - top) <= touchSlopPx) activeEdges |= EDGE_TOP;
                if (Math.abs(y - bottom) <= touchSlopPx) activeEdges |= EDGE_BOTTOM;
                if (activeEdges != EDGE_NONE) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;

            case MotionEvent.ACTION_MOVE:
                if (activeEdges == EDGE_NONE) return false;
                float nx = clamp(x / w, 0f, 1f);
                float ny = clamp(y / h, 0f, 1f);
                if ((activeEdges & EDGE_LEFT) != 0) normCrop.left = clamp(nx, 0f, normCrop.right - 0.15f);
                if ((activeEdges & EDGE_RIGHT) != 0) normCrop.right = clamp(nx, normCrop.left + 0.15f, 1f);
                if ((activeEdges & EDGE_TOP) != 0) normCrop.top = clamp(ny, 0f, normCrop.bottom - 0.15f);
                if ((activeEdges & EDGE_BOTTOM) != 0) normCrop.bottom = clamp(ny, normCrop.top + 0.15f, 1f);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activeEdges = EDGE_NONE;
                performClick();
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
