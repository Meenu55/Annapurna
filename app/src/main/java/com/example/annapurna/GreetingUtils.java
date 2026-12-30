// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import androidx.annotation.StringRes;

import java.util.Calendar;
import java.util.Random;

public class GreetingUtils {

    @StringRes
    private static final int[] WELCOME_LINES = {
            R.string.welcome_line_1,
            R.string.welcome_line_2,
            R.string.welcome_line_3,
            R.string.welcome_line_4,
            R.string.welcome_line_5
    };

    public static String getTimeBasedGreeting(Context context) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return context.getString(getTimeBasedGreetingRes(hour));
    }

    /** Returns the greeting string resource for the given hour of day (0-23). */
    @StringRes
    public static int getTimeBasedGreetingRes(int hour) {
        if (hour >= 5 && hour < 12) {
            return R.string.greeting_morning;
        } else if (hour >= 12 && hour < 17) {
            return R.string.greeting_afternoon;
        } else if (hour >= 17 && hour < 21) {
            return R.string.greeting_evening;
        } else {
            return R.string.greeting_late_night;
        }
    }

    public static String getRandomWelcomeLine(Context context) {
        return context.getString(getRandomWelcomeLineRes());
    }

    @StringRes
    public static int getRandomWelcomeLineRes() {
        int index = new Random().nextInt(WELCOME_LINES.length);
        return WELCOME_LINES[index];
    }

    /** Returns a seasonal or festival greeting subtitle resource, or 0 when none applies. */
    @StringRes
    public static int getSeasonalGreetingSubtitleRes(int month1To12, int dayOfMonth) {
        if (month1To12 == 1 && (dayOfMonth == 14 || dayOfMonth == 15)) {
            return R.string.greeting_season_makarsankranti;
        }
        if (month1To12 == 3 && dayOfMonth >= 1 && dayOfMonth <= 25) {
            return R.string.greeting_season_holi;
        }
        if (month1To12 >= 6 && month1To12 <= 8) {
            return R.string.greeting_season_monsoon;
        }
        if (month1To12 == 9 && dayOfMonth <= 15) {
            return R.string.greeting_season_onam;
        }
        if (month1To12 == 10 && dayOfMonth >= 15 || month1To12 == 11 && dayOfMonth <= 15) {
            return R.string.greeting_season_diwali;
        }
        return 0;
    }

    public static String getSeasonalGreetingSubtitle(Context context) {
        if (context == null) return "";
        Calendar cal = Calendar.getInstance();
        int res = getSeasonalGreetingSubtitleRes(
                cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        return res == 0 ? "" : context.getString(res);
    }
}
