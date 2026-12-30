// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/**
 * Custom Canvas view rendering three circular progress rings for daily Protein,
 * Carbs, and Fats targets with zero allocations inside {@link #onDraw(Canvas)}.
 */
public class MacroTargetRingsView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pctPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private final int[] percents = new int[3];
    private final int[] ringColors = new int[3];
    private final String[] ringLabels = new String[3];
    private final String[] ringValueTexts = new String[3];
    private float strokePx;

    public MacroTargetRingsView(Context context) {
        super(context);
        init(context);
    }

    public MacroTargetRingsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public MacroTargetRingsView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        strokePx = dpToPx(8f);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokePx);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(resolveAttrColor(context, R.attr.kitchenOutline, 0xFFE8E2DC));
        trackPaint.setAlpha(255);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(strokePx);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        pctPaint.setTextSize(spToPx(14f));
        pctPaint.setFakeBoldText(true);
        pctPaint.setTextAlign(Paint.Align.CENTER);
        pctPaint.setColor(resolveAttrColor(context, R.attr.kitchenTextMain, 0xFF1C1B1F));

        labelPaint.setTextSize(spToPx(12f));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setColor(resolveAttrColor(context, R.attr.kitchenTextSecondary, 0xFF5A5A5A));

        ringColors[0] = resolveAttrColor(context, R.attr.kitchenPrimary,
                ContextCompat.getColor(context, R.color.success));
        ringColors[1] = 0xFFD97706; // Amber for carbs
        ringColors[2] = 0xFF64748B; // Slate for fats

        ringLabels[0] = context.getString(R.string.macro_axis_protein);
        ringLabels[1] = context.getString(R.string.macro_axis_carbs);
        ringLabels[2] = context.getString(R.string.macro_axis_fats);

        ringValueTexts[0] = "0%";
        ringValueTexts[1] = "0%";
        ringValueTexts[2] = "0%";
    }

    public void setRingState(@NonNull GymProteinAndPhaseEngine.MacroRingState state) {
        percents[0] = clampPct(state.proteinPct);
        percents[1] = clampPct(state.carbsPct);
        percents[2] = clampPct(state.fatsPct);

        ringValueTexts[0] = percents[0] + "%";
        ringValueTexts[1] = percents[1] + "%";
        ringValueTexts[2] = percents[2] + "%";

        setContentDescription(getContext().getString(
                R.string.gym_rings_content_desc, percents[0], percents[1], percents[2]));
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = (int) dpToPx(280f) + getPaddingLeft() + getPaddingRight();
        int desiredHeight = (int) dpToPx(118f) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float availW = getWidth() - getPaddingLeft() - getPaddingRight();
        float availH = getHeight() - getPaddingTop() - getPaddingBottom();
        if (availW <= 0f || availH <= 0f) return;

        float slotW = availW / 3f;
        float labelSpace = dpToPx(24f);
        float diameter = Math.max(dpToPx(44f), Math.min(slotW - dpToPx(18f), availH - labelSpace - strokePx));
        float radius = diameter / 2f;
        float cy = getPaddingTop() + (availH - labelSpace) / 2f;

        for (int i = 0; i < 3; i++) {
            float cx = getPaddingLeft() + slotW * i + slotW / 2f;
            arcBounds.set(cx - radius, cy - radius, cx + radius, cy + radius);

            canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint);
            arcPaint.setColor(ringColors[i]);
            float sweep = (percents[i] / 100f) * 360f;
            if (sweep > 0f) {
                canvas.drawArc(arcBounds, -90f, sweep, false, arcPaint);
            }

            float pctBaseline = cy - (pctPaint.ascent() + pctPaint.descent()) / 2f;
            canvas.drawText(ringValueTexts[i], cx, pctBaseline, pctPaint);

            float labelBaseline = cy + radius + dpToPx(18f);
            canvas.drawText(ringLabels[i], cx, labelBaseline, labelPaint);
        }
    }

    private static int clampPct(int pct) {
        return Math.max(0, Math.min(100, pct));
    }

    private int resolveAttrColor(Context context, int attrRes, int fallback) {
        TypedValue tv = new TypedValue();
        if (context.getTheme().resolveAttribute(attrRes, tv, true)) {
            return tv.data;
        }
        return fallback;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }
}
