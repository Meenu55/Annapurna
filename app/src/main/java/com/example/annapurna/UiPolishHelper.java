package com.example.annapurna;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared UI polish helpers for progressive visual cues, formatting,
 * dashed empty states, haptic ticks, and anchored rounded Snackbars.
 */
public final class UiPolishHelper {

    private static final Pattern STEP_HIGHLIGHT_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\s*(?:to|-)\\s*\\d+)?\\s*(?:min(?:s|ute|utes)?|hr(?:s|hour|hours)?|sec(?:s|ond|onds)?|whistle(?:s)?|°\\s*[CF]|deg(?:rees)?\\s*[CF]?|C|F))\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern GROUP_HEADING_PATTERN = Pattern.compile(
            "^(?:for\\s+(?:the\\s+)?[\\p{L}0-9\\s]{2,40}|[\\p{L}\\s]{2,30}:)$",
            Pattern.CASE_INSENSITIVE
    );

    private UiPolishHelper() {}

    /**
     * Shows a rounded Snackbar anchored above an optional bottom bar so navigation stays unobstructed.
     */
    @NonNull
    public static Snackbar showAnchoredSnackbar(
            @NonNull View root,
            @Nullable View anchorView,
            @NonNull CharSequence message,
            int duration
    ) {
        Snackbar snackbar = Snackbar.make(root, message, duration);
        if (anchorView != null && anchorView.getVisibility() == View.VISIBLE) {
            snackbar.setAnchorView(anchorView);
        }
        View view = snackbar.getView();
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dpToPx(view.getContext(), 14));
        bg.setColor(0xFF2B241E);
        view.setBackground(bg);
        TextView text = view.findViewById(com.google.android.material.R.id.snackbar_text);
        if (text != null) {
            text.setTextColor(Color.WHITE);
            text.setMaxLines(3);
        }
        snackbar.show();
        return snackbar;
    }

    public static float dpToPx(@NonNull Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    /**
     * Returns true when scroll delta crosses the threshold to collapse or expand the home header.
     */
    public static boolean shouldCollapseHeader(int dy, boolean currentlyCollapsed) {
        if (!currentlyCollapsed && dy > 16) {
            return true;
        }
        if (currentlyCollapsed && dy < -12) {
            return false;
        }
        return currentlyCollapsed;
    }

    /**
     * Formats an active filter count pill label such as "3 filters active".
     */
    @NonNull
    public static String formatActiveFilterBadge(@NonNull Context context, int count) {
        if (count <= 0) {
            return "";
        }
        if (count == 1) {
            return context.getString(R.string.home_active_filter_single);
        }
        return context.getString(R.string.home_active_filters_count, count);
    }

    /**
     * Formats a chip label with a subtle count badge when count is positive.
     */
    @NonNull
    public static String formatChipLabelWithCount(@NonNull String baseLabel, int count) {
        if (count <= 0) {
            return baseLabel;
        }
        return baseLabel + " (" + count + ")";
    }

    /**
     * Formats ingredient checklist progress such as "5 of 9 gathered".
     */
    @NonNull
    public static String formatChecklistProgress(@NonNull Context context, int checked, int total) {
        return context.getString(R.string.detail_ingredients_progress, Math.max(0, checked), Math.max(0, total));
    }

    /**
     * Highlights cooking durations, whistle counts, and temperatures inside instruction text.
     */
    @NonNull
    public static CharSequence highlightTimersAndTemps(@Nullable CharSequence rawSteps, int highlightBgColor) {
        if (rawSteps == null || rawSteps.length() == 0) {
            return "";
        }
        SpannableStringBuilder ssb = new SpannableStringBuilder(rawSteps);
        Matcher matcher = STEP_HIGHLIGHT_PATTERN.matcher(rawSteps);
        int softBg = ColorUtils.setAlphaComponent(highlightBgColor, 36);
        while (matcher.find()) {
            ssb.setSpan(new BackgroundColorSpan(softBg), matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ssb.setSpan(new android.text.style.ForegroundColorSpan(highlightBgColor), matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ssb.setSpan(new StyleSpan(Typeface.BOLD), matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return ssb;
    }

    /**
     * Identifies ingredient section headings such as "For the dough:" or "For the tadka".
     */
    public static boolean isIngredientGroupHeading(@Nullable String rawLine) {
        if (rawLine == null) {
            return false;
        }
        String trimmed = rawLine.trim();
        if (trimmed.isEmpty() || trimmed.length() > 45) {
            return false;
        }
        return GROUP_HEADING_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Strips trailing colons from section headings for clean pill rendering.
     */
    @NonNull
    public static String formatIngredientGroupHeader(@NonNull String rawLine) {
        String trimmed = rawLine.trim();
        while (trimmed.endsWith(":")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        }
        return trimmed;
    }

    /**
     * Builds a short human friendly source pill label for hero overlays.
     */
    @NonNull
    public static String formatSourceBadgeLabel(@Nullable String videoSource, @Nullable String videoUrl) {
        String src = videoSource == null ? "" : videoSource.trim().toLowerCase(Locale.ROOT);
        String url = videoUrl == null ? "" : videoUrl.trim().toLowerCase(Locale.ROOT);
        if (src.contains("youtube") || url.contains("youtube.com") || url.contains("youtu.be")) {
            return "YouTube";
        }
        if (src.contains("instagram") || url.contains("instagram.com")) {
            return "Instagram";
        }
        if (src.contains("tiktok") || url.contains("tiktok.com")) {
            return "TikTok";
        }
        if (src.contains("pinterest") || url.contains("pinterest.")) {
            return "Pinterest";
        }
        if (!url.isEmpty() && (url.startsWith("http://") || url.startsWith("https://"))) {
            return "Web";
        }
        if (!src.isEmpty() && !"manual".equals(src) && !"none".equals(src)) {
            return Character.toUpperCase(src.charAt(0)) + src.substring(1);
        }
        return "Manual";
    }

    /**
     * Returns a single line truncated peek preview for the next cooking step.
     */
    @NonNull
    public static String buildNextStepPreview(@Nullable String nextStep) {
        if (nextStep == null) {
            return "";
        }
        String singleLine = nextStep.replaceAll("\\s+", " ").trim();
        if (singleLine.length() > 72) {
            return singleLine.substring(0, 69).trim() + "...";
        }
        return singleLine;
    }

    /**
     * Counts non empty lines in multi line ingredient or instruction fields.
     */
    public static int countNonEmptyLines(@Nullable String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String line : text.split("\\r?\\n")) {
            if (!line.trim().isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns true when text starts with http or https and looks like a shareable link.
     */
    public static boolean isValidHttpUrl(@Nullable String text) {
        if (text == null) {
            return false;
        }
        String trimmed = text.trim();
        return (trimmed.startsWith("http://") || trimmed.startsWith("https://"))
                && trimmed.length() > 10
                && !trimmed.contains(" ");
    }

    /**
     * Returns a user friendly status label for progressive URL import stages.
     */
    @NonNull
    public static String formatImportStageLabel(@NonNull Context context, int stage) {
        switch (stage) {
            case 1:
                return context.getString(R.string.import_stage_fetching);
            case 2:
                return context.getString(R.string.import_stage_parsing);
            case 3:
                return context.getString(R.string.import_stage_macros);
            default:
                return context.getString(R.string.import_stage_fetching);
        }
    }

    /**
     * Creates a subtle dashed rounded card drawable for unfilled meal planner slots.
     */
    @NonNull
    public static GradientDrawable createDashedCardDrawable(
            int strokeColor,
            int fillColor,
            float cornerRadiusPx,
            float strokeWidthPx
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(cornerRadiusPx);
        drawable.setColor(fillColor);
        drawable.setStroke(Math.max(1, Math.round(strokeWidthPx)), strokeColor, strokeWidthPx * 6f, strokeWidthPx * 4f);
        return drawable;
    }

    /**
     * Performs a subtle kitchen haptic tick when stepping through recipes or toggling timers.
     */
    public static void performGentleHaptic(@Nullable View view) {
        if (view == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    /**
     * Enables smooth horizontal edge fading on chip scroll strips.
     */
    public static void applyHorizontalFadeEdge(@Nullable HorizontalScrollView scrollView) {
        if (scrollView == null) {
            return;
        }
        scrollView.setHorizontalFadingEdgeEnabled(true);
        scrollView.setFadingEdgeLength(Math.round(dpToPx(scrollView.getContext(), 24)));
    }

    /**
     * Formats meal planner dot indicators representing how many of 4 daily slots are planned.
     */
    @NonNull
    public static String formatDayFillDots(int filledCount) {
        int clamped = Math.max(0, Math.min(4, filledCount));
        if (clamped == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clamped; i++) {
            sb.append('\u2022');
        }
        return sb.toString();
    }
}
