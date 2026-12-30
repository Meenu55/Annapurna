// SPDX-License-Identifier: MIT
package com.example.annapurna;

import android.widget.PopupMenu;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPopupMenu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(application = AnnapurnaApp.class, sdk = 35)
public class GrocerySortPreferenceTest {

    @Test
    public void sortSelectionSurvivesFreshLaunchAndCanBeChangedBack() {
        selectAndReopen(GroceryListActivity.SORT_CATEGORY, R.string.sort_grocery_category);
        selectAndReopen(GroceryListActivity.SORT_AZ, R.string.sort_az);
        selectAndReopen(GroceryListActivity.SORT_DEFAULT, R.string.sort_grocery_default);
    }

    private void selectAndReopen(int mode, int label) {
        try (ActivityController<GroceryListActivity> controller =
                     Robolectric.buildActivity(GroceryListActivity.class)) {
            GroceryListActivity activity = controller.setup().get();
            activity.findViewById(R.id.btnSortGrocery).performClick();
            PopupMenu menu = ShadowPopupMenu.getLatestPopupMenu();
            assertTrue(shadowOf(menu).getOnMenuItemClickListener()
                    .onMenuItemClick(menu.getMenu().findItem(mode)));
            menu.dismiss();
        }

        // A fresh activity has no saved instance state to mask a missing preference.
        try (ActivityController<GroceryListActivity> controller =
                     Robolectric.buildActivity(GroceryListActivity.class)) {
            GroceryListActivity activity = controller.setup().get();
            assertEquals(activity.getString(R.string.desc_sort_grocery_current, activity.getString(label)),
                    activity.findViewById(R.id.btnSortGrocery).getContentDescription());
            activity.findViewById(R.id.btnSortGrocery).performClick();
            PopupMenu menu = ShadowPopupMenu.getLatestPopupMenu();
            assertTrue(menu.getMenu().findItem(mode).isChecked());
            menu.dismiss();
        }
    }
}
