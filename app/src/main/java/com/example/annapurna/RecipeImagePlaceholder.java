package com.example.annapurna;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.color.MaterialColors;

/** Shared, theme-aware placeholder for recipe photos. */
final class RecipeImagePlaceholder {

    private RecipeImagePlaceholder() {
    }

    static Drawable create(View view) {
        Drawable background = new ColorDrawable(
                MaterialColors.getColor(view, R.attr.kitchenPrimaryContainer));
        Drawable icon = DrawableCompat.wrap(AppCompatResources.getDrawable(
                view.getContext(), R.drawable.ic_restaurant_menu)).mutate();
        DrawableCompat.setTint(icon,
                MaterialColors.getColor(view, R.attr.kitchenOnPrimaryContainer));

        // No intrinsic size, so centerCrop does not enlarge the icon.
        LayerDrawable placeholder = new LayerDrawable(new Drawable[]{background, icon}) {
            @Override
            public int getIntrinsicWidth() {
                return -1;
            }

            @Override
            public int getIntrinsicHeight() {
                return -1;
            }
        };
        int size = Math.round(30 * view.getResources().getDisplayMetrics().density);
        placeholder.setLayerSize(1, size, size);
        placeholder.setLayerGravity(1, Gravity.CENTER);
        return placeholder;
    }
}