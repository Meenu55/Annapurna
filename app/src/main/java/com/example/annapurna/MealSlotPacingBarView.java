// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Compact 4 segment horizontal pacing bar showing Breakfast, Lunch, Snacks,
 * and Dinner share of the day's calories inside the Meal Planner.
 */
public class MealSlotPacingBarView extends View {

    private final Paint paintTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBreakfast = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLunch = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSnacks = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintDinner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint[] segmentPaints = new Paint[]{
            paintBreakfast, paintLunch, paintSnacks, paintDinner
    };
    private final int[] segmentValues = new int[4];
    private final RectF rect = new RectF();

    private int breakfastPct;
    private int lunchPct;
    private int snacksPct;
    private int dinnerPct;

    public MealSlotPacingBarView(Context context) {
        super(context);
        init();
    }

    public MealSlotPacingBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MealSlotPacingBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paintTrack.setColor(Color.argb(45, 0, 0, 0));
        // Distinct spice inspired hues with clear visual contrast on light and dark cards.
        paintBreakfast.setColor(Color.parseColor("#E6A23C")); // Warm haldi gold
        paintLunch.setColor(Color.parseColor("#3E8E5A"));     // Tulsi green
        paintSnacks.setColor(Color.parseColor("#7D5BA6"));    // Cardamom plum
        paintDinner.setColor(Color.parseColor("#C8553D"));    // Kesar terracotta
    }

    public void setPacingPercentages(int breakfastPct, int lunchPct, int snacksPct, int dinnerPct) {
        this.breakfastPct = Math.max(0, breakfastPct);
        this.lunchPct = Math.max(0, lunchPct);
        this.snacksPct = Math.max(0, snacksPct);
        this.dinnerPct = Math.max(0, dinnerPct);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float radius = h / 2f;
        rect.set(0f, 0f, w, h);
        canvas.drawRoundRect(rect, radius, radius, paintTrack);

        int sum = breakfastPct + lunchPct + snacksPct + dinnerPct;
        if (sum <= 0) {
            return;
        }
        float gap = getResources().getDisplayMetrics().density * 2f;
        segmentValues[0] = breakfastPct;
        segmentValues[1] = lunchPct;
        segmentValues[2] = snacksPct;
        segmentValues[3] = dinnerPct;

        int nonZero = 0;
        for (int v : segmentValues) {
            if (v > 0) nonZero++;
        }
        float totalGaps = Math.max(0, nonZero - 1) * gap;
        float available = Math.max(0f, w - totalGaps);
        float cursor = 0f;
        for (int i = 0; i < segmentValues.length; i++) {
            if (segmentValues[i] <= 0) continue;
            float segWidth = available * (segmentValues[i] / (float) sum);
            float right = Math.min(w, cursor + segWidth);
            rect.set(cursor, 0f, right, h);
            canvas.drawRoundRect(rect, radius, radius, segmentPaints[i]);
            cursor = right + gap;
        }
    }
}
