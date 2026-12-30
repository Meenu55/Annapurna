// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.annapurna.databinding.ActivityMealPlannerBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

public class MealPlannerActivity extends BaseActivity {

    private static final String[] CANONICAL_DAYS = new String[]{
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };

    private static final String STATE_CURRENT_DAY = "current_day";

    private ActivityMealPlannerBinding binding;
    private String currentDay = "Monday";
    private AppDatabase db;
    private ExecutorService diskExecutor;
    private final Map<String, MealPlanEntity> currentDayPlans = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMealPlannerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getInstance(getApplicationContext());
        diskExecutor = ((AnnapurnaApp) getApplication()).getDiskIOExecutor();

        binding.btnMealPlannerBack.setOnClickListener(v -> finish());
        AccessibilityUtils.setHeading(binding.tvSelectedDayHeader);

        // Keep the selected day across a fold/unfold or rotation resize.
        String savedDay = savedInstanceState != null
                ? savedInstanceState.getString(STATE_CURRENT_DAY) : null;
        currentDay = isCanonicalDay(savedDay) ? savedDay : getTodayCanonicalDay();
        applyAdaptivePlannerLayout();
        binding.tvSelectedDayHeader.setText(getString(R.string.day_meal_schedule, localizeDay(currentDay)));
        selectChipForDay(binding.cgDaysOfWeek, currentDay);
        setupDaySelector(binding.cgDaysOfWeek);
        setupSlotListeners();
        updateSlotUI("Breakfast", binding.cardBreakfast,
                binding.tvBreakfastRecipeName, binding.btnPlanBreakfast);
        updateSlotUI("Lunch", binding.cardLunch,
                binding.tvLunchRecipeName, binding.btnPlanLunch);
        updateSlotUI("Snacks", binding.cardSnacks,
                binding.tvSnacksRecipeName, binding.btnPlanSnacks);
        updateSlotUI("Dinner", binding.cardDinner,
                binding.tvDinnerRecipeName, binding.btnPlanDinner);

        binding.btnGenerateGroceryList.setOnClickListener(v -> generateGroceryListFromWeekPlan());
        binding.btnShareMealPlan.setOnClickListener(v -> showShareMealPlanDialog());
        binding.btnShareMealPlan.setOnLongClickListener(v -> {
            diskExecutor.execute(() -> {
                List<MealPlanEntity> plans = db.mealPlanDao().getAllMealPlansList();
                List<RecipeEntity> recipes = db.recipeDao().getAllRecipesList();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    MealPlannerToolsDialogHelper.showMenu(this, plans, recipes, shifted ->
                            diskExecutor.execute(() -> {
                                db.mealPlanDao().clearAllMealPlans();
                                db.mealPlanDao().insertMealPlans(shifted);
                                TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
                                runOnUiThread(() -> {
                                    if (!isFinishing() && !isDestroyed()) {
                                        Toast.makeText(this, R.string.planner_tools_shifted_toast, Toast.LENGTH_SHORT).show();
                                        loadMealPlansForDay(currentDay);
                                    }
                                });
                            }));
                });
            });
            return true;
        });
        binding.btnCopyDay.setOnClickListener(v -> openCopyDayDialog());
        binding.btnClearWeek.setOnClickListener(v -> confirmClearWeek());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CURRENT_DAY, currentDay);
    }

    private static boolean isCanonicalDay(String day) {
        if (day == null) {
            return false;
        }
        for (String canonical : CANONICAL_DAYS) {
            if (canonical.equals(day)) {
                return true;
            }
        }
        return false;
    }

    /**
     * On medium/expanded windows, arrange the four meal slots as a 2x2 grid
     * so the extra width is used while each slot stays readable. Compact
     * windows keep the stacked single column from the layout file. The cards
     * themselves (and their listeners) are moved, not recreated.
     */
    private void applyAdaptivePlannerLayout() {
        int windowWidthDp = getResources().getConfiguration().screenWidthDp;
        if (AdaptiveLayout.mealPlannerColumns(windowWidthDp) < 2) {
            return;
        }
        LinearLayout container = binding.layoutPlannerSlots;
        View[] cards = {binding.cardBreakfast, binding.cardLunch,
                binding.cardSnacks, binding.cardDinner};
        for (View card : cards) {
            container.removeView(card);
        }
        int gapPx = Math.round(6 * getResources().getDisplayMetrics().density);
        int rowBottomPx = Math.round(12 * getResources().getDisplayMetrics().density);
        // Insert the rows after the daily nutrition card (index 0).
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 2; col++) {
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (col == 0) {
                    cardParams.setMarginEnd(gapPx);
                } else {
                    cardParams.setMarginStart(gapPx);
                }
                row.addView(cards[rowIndex * 2 + col], cardParams);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = rowBottomPx;
            container.addView(row, 1 + rowIndex, rowParams);
        }
    }

    private String getTodayCanonicalDay() {
        switch (Calendar.getInstance(Locale.US).get(Calendar.DAY_OF_WEEK)) {
            case Calendar.TUESDAY:
                return "Tuesday";
            case Calendar.WEDNESDAY:
                return "Wednesday";
            case Calendar.THURSDAY:
                return "Thursday";
            case Calendar.FRIDAY:
                return "Friday";
            case Calendar.SATURDAY:
                return "Saturday";
            case Calendar.SUNDAY:
                return "Sunday";
            case Calendar.MONDAY:
            default:
                return "Monday";
        }
    }

    private void selectChipForDay(ChipGroup cgDaysOfWeek, String day) {
        if (cgDaysOfWeek == null) return;
        if ("Tuesday".equals(day)) cgDaysOfWeek.check(R.id.chipTuesday);
        else if ("Wednesday".equals(day)) cgDaysOfWeek.check(R.id.chipWednesday);
        else if ("Thursday".equals(day)) cgDaysOfWeek.check(R.id.chipThursday);
        else if ("Friday".equals(day)) cgDaysOfWeek.check(R.id.chipFriday);
        else if ("Saturday".equals(day)) cgDaysOfWeek.check(R.id.chipSaturday);
        else if ("Sunday".equals(day)) cgDaysOfWeek.check(R.id.chipSunday);
        else cgDaysOfWeek.check(R.id.chipMonday);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMealPlansForDay(currentDay);
    }

    private void setupDaySelector(ChipGroup cgDaysOfWeek) {
        if (cgDaysOfWeek == null) return;

        cgDaysOfWeek.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int checkedId = checkedIds.isEmpty() ? View.NO_ID : checkedIds.get(0);
            if (checkedId == R.id.chipMonday) currentDay = "Monday";
            else if (checkedId == R.id.chipTuesday) currentDay = "Tuesday";
            else if (checkedId == R.id.chipWednesday) currentDay = "Wednesday";
            else if (checkedId == R.id.chipThursday) currentDay = "Thursday";
            else if (checkedId == R.id.chipFriday) currentDay = "Friday";
            else if (checkedId == R.id.chipSaturday) currentDay = "Saturday";
            else if (checkedId == R.id.chipSunday) currentDay = "Sunday";

            binding.tvSelectedDayHeader.setText(getString(R.string.day_meal_schedule, localizeDay(currentDay)));
            AccessibilityUtils.announce(binding.getRoot(), getString(
                    R.string.announce_day_selected, localizeDay(currentDay)));
            loadMealPlansForDay(currentDay);
        });
    }

    private void setupSlotListeners() {
        binding.btnPlanBreakfast.setOnClickListener(v -> openRecipePickerDialog("Breakfast"));
        binding.btnPlanLunch.setOnClickListener(v -> openRecipePickerDialog("Lunch"));
        binding.btnPlanSnacks.setOnClickListener(v -> openRecipePickerDialog("Snacks"));
        binding.btnPlanDinner.setOnClickListener(v -> openRecipePickerDialog("Dinner"));

        binding.cardBreakfast.setOnClickListener(v -> openPlannedRecipe("Breakfast"));
        binding.cardBreakfast.setOnLongClickListener(v -> confirmClearSingleSlot("Breakfast"));

        binding.cardLunch.setOnClickListener(v -> openPlannedRecipe("Lunch"));
        binding.cardLunch.setOnLongClickListener(v -> confirmClearSingleSlot("Lunch"));

        binding.cardSnacks.setOnClickListener(v -> openPlannedRecipe("Snacks"));
        binding.cardSnacks.setOnLongClickListener(v -> confirmClearSingleSlot("Snacks"));

        binding.cardDinner.setOnClickListener(v -> openPlannedRecipe("Dinner"));
        binding.cardDinner.setOnLongClickListener(v -> confirmClearSingleSlot("Dinner"));
    }

    private boolean confirmClearSingleSlot(String mealType) {
        MealPlanEntity plan = currentDayPlans.get(mealType);
        if (plan == null || plan.getRecipeId() <= 0) {
            return false;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_clear_meal_plan)
                .setMessage(getString(R.string.dialog_clear_slot_message, localizeDay(currentDay), localizeMealType(mealType)))
                .setPositiveButton(R.string.action_remove, (d, w) -> clearMealSlot(currentDay, mealType))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
        return true;
    }

    private void confirmClearWeek() {
      diskExecutor.execute(() -> {
          List<MealPlanEntity> all = db.mealPlanDao().getAllMealPlansList();
          runOnUiThread(() -> {
              if (isFinishing() || isDestroyed()) return;
              if (all.isEmpty()) {
                  Toast.makeText(this, R.string.toast_no_meals_planned_week, Toast.LENGTH_SHORT).show();
                  return;
              }
              new MaterialAlertDialogBuilder(this)
                      .setTitle(R.string.dialog_clear_week_title)
                      .setMessage(R.string.dialog_clear_week_message)
                      .setPositiveButton(R.string.action_clear_week, (d, w) -> {
                          final List<MealPlanEntity> backup = new ArrayList<>(all);
                          diskExecutor.execute(() -> {
                              db.mealPlanDao().clearAllMealPlans();
                              TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
                              runOnUiThread(() -> {
                                  if (!isFinishing() && !isDestroyed()) {
                                      loadMealPlansForDay(currentDay);
                                      com.google.android.material.snackbar.Snackbar.make(
                                              binding.getRoot(),
                                              R.string.toast_week_cleared,
                                              com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                                              .setAction(R.string.action_undo, v -> diskExecutor.execute(() -> {
                                                  db.mealPlanDao().insertMealPlans(backup);
                                                  TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
                                                  runOnUiThread(() -> {
                                                      if (!isFinishing() && !isDestroyed()) {
                                                          loadMealPlansForDay(currentDay);
                                                      }
                                                  });
                                              }))
                                              .show();
                                  }
                              });
                          });
                      })
                      .setNegativeButton(R.string.action_cancel, null)
                      .show();
              });
          });
    }   

    private void openPlannedRecipe(String mealType) {
        MealPlanEntity plan = currentDayPlans.get(mealType);
        if (plan == null || plan.getRecipeId() <= 0) {
            openRecipePickerDialog(mealType);
            return;
        }
        Intent intent = new Intent(this, RecipeDetailActivity.class);
        intent.putExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, plan.getRecipeId());
        startActivity(intent);
    }

    private void loadMealPlansForDay(String day) {
        diskExecutor.execute(() -> {
            List<MealPlanEntity> plans = db.mealPlanDao().getMealPlansForDay(day);
            List<MealPlanEntity> allWeekPlans = db.mealPlanDao().getAllMealPlansList();
            Map<String, Integer> dayFillCounts = new HashMap<>();
            if (allWeekPlans != null) {
                for (MealPlanEntity wp : allWeekPlans) {
                    if (wp.getDayOfWeek() != null && wp.getRecipeName() != null && !wp.getRecipeName().trim().isEmpty()) {
                        Integer prevObj = dayFillCounts.get(wp.getDayOfWeek());
                        int prev = prevObj != null ? prevObj : 0;
                        dayFillCounts.put(wp.getDayOfWeek(), prev + 1);
                    }
                }
            }
            Map<String, MealPlanEntity> planMap = new HashMap<>();
            Map<String, Integer> mealKcalMap = new HashMap<>();
            Map<String, Integer> mealProtMap = new HashMap<>();
            int totalCal = 0, totalProt = 0, totalCarb = 0, totalFat = 0;

            for (MealPlanEntity p : plans) {
                planMap.put(p.getMealType(), p);
                RecipeEntity r = db.recipeDao().getRecipeByIdDirect(p.getRecipeId());
                if (r != null) {
                    int rCal = safeParseInt(r.getCalories());
                    int rProt = safeParseInt(r.getProtein());
                    mealKcalMap.put(p.getMealType(), rCal);
                    mealProtMap.put(p.getMealType(), rProt);
                    totalCal += rCal;
                    totalProt += rProt;
                    totalCarb += safeParseInt(r.getCarbs());
                    totalFat += safeParseInt(r.getFats());
                }
            }

            final int bCalVal = mapGetOrZero(mealKcalMap, "Breakfast");
            final int lCalVal = mapGetOrZero(mealKcalMap, "Lunch");
            final int sCalVal = mapGetOrZero(mealKcalMap, "Snacks");
            final int dCalVal = mapGetOrZero(mealKcalMap, "Dinner");
            final int bProtVal = mapGetOrZero(mealProtMap, "Breakfast");
            final int lProtVal = mapGetOrZero(mealProtMap, "Lunch");
            final int sProtVal = mapGetOrZero(mealProtMap, "Snacks");
            final int dProtVal = mapGetOrZero(mealProtMap, "Dinner");
            final SmartPairingAndSwapUtil.MealSlotPacing pacing =
                    SmartPairingAndSwapUtil.calculateMealSlotPacing(
                            bCalVal, lCalVal, sCalVal, dCalVal,
                            bProtVal, lProtVal, sProtVal, dProtVal);

            final String summary = getString(
                    R.string.daily_nutrition_format,
                    String.valueOf(totalCal),
                    String.valueOf(totalProt),
                    String.valueOf(totalCarb),
                    String.valueOf(totalFat)
            );

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                currentDayPlans.clear();
                currentDayPlans.putAll(planMap);

                updateDayChipDots(dayFillCounts);
                updateSlotUI("Breakfast", binding.cardBreakfast,
                        binding.tvBreakfastRecipeName, binding.btnPlanBreakfast, bCalVal);
                updateSlotUI("Lunch", binding.cardLunch,
                        binding.tvLunchRecipeName, binding.btnPlanLunch, lCalVal);
                updateSlotUI("Snacks", binding.cardSnacks,
                        binding.tvSnacksRecipeName, binding.btnPlanSnacks, sCalVal);
                updateSlotUI("Dinner", binding.cardDinner,
                        binding.tvDinnerRecipeName, binding.btnPlanDinner, dCalVal);

                binding.tvDailyNutritionSummary.setText(summary);
                updateMealSlotPacingUi(pacing);
            });
        });
    }

    private void updateMealSlotPacingUi(SmartPairingAndSwapUtil.MealSlotPacing pacing) {
        if (pacing == null || pacing.totalCal <= 0) {
            binding.mealSlotPacingBar.setVisibility(View.GONE);
            binding.tvDailyPacingSummary.setVisibility(View.GONE);
            binding.tvDailyPacingHint.setVisibility(View.GONE);
            return;
        }
        binding.mealSlotPacingBar.setVisibility(View.VISIBLE);
        binding.tvDailyPacingSummary.setVisibility(View.VISIBLE);
        binding.tvDailyPacingHint.setVisibility(View.VISIBLE);
        binding.mealSlotPacingBar.setPacingPercentages(
                pacing.breakfastPct, pacing.lunchPct, pacing.snacksPct, pacing.dinnerPct);
        String pacingText = getString(
                R.string.meal_pacing_split_format,
                pacing.breakfastPct, pacing.lunchPct, pacing.snacksPct, pacing.dinnerPct);
        binding.tvDailyPacingSummary.setText(pacingText);
        binding.mealSlotPacingBar.setContentDescription(pacingText);

        int hintRes;
        if ("light_morning".equals(pacing.adviceCode)) {
            hintRes = R.string.meal_pacing_hint_light_morning;
        } else if ("heavy_dinner".equals(pacing.adviceCode)) {
            hintRes = R.string.meal_pacing_hint_heavy_dinner;
        } else if ("low_protein_morning".equals(pacing.adviceCode)) {
            hintRes = R.string.meal_pacing_hint_low_protein_morning;
        } else {
            hintRes = R.string.meal_pacing_hint_balanced;
        }
        binding.tvDailyPacingHint.setText(hintRes);
    }

    private int mapGetOrZero(Map<String, Integer> map, String key) {
        Integer value = map.get(key);
        return value != null ? value : 0;
    }

    private int safeParseInt(String val) {
        if (val == null || val.trim().isEmpty()) return 0;
        try {
            return (int) Math.round(Double.parseDouble(val.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void updateDayChipDots(Map<String, Integer> dayFillCounts) {
        updateSingleDayChip(binding.chipMonday, "Monday", dayFillCounts);
        updateSingleDayChip(binding.chipTuesday, "Tuesday", dayFillCounts);
        updateSingleDayChip(binding.chipWednesday, "Wednesday", dayFillCounts);
        updateSingleDayChip(binding.chipThursday, "Thursday", dayFillCounts);
        updateSingleDayChip(binding.chipFriday, "Friday", dayFillCounts);
        updateSingleDayChip(binding.chipSaturday, "Saturday", dayFillCounts);
        updateSingleDayChip(binding.chipSunday, "Sunday", dayFillCounts);
    }

    private void updateSingleDayChip(com.google.android.material.chip.Chip chip, String dayKey,
                                     Map<String, Integer> dayFillCounts) {
        if (chip == null) return;
        Integer countObj = dayFillCounts.get(dayKey);
        int count = countObj != null ? countObj : 0;
        String dots = UiPolishHelper.formatDayFillDots(count);
        String shortLabel = localizeDay(dayKey);
        if (shortLabel.length() > 3) {
            shortLabel = shortLabel.substring(0, 3);
        }
        chip.setText(dots.isEmpty() ? shortLabel : shortLabel + " " + dots);
    }

    private void updateSlotUI(String mealType, View card,
                              TextView tvRecipeName, MaterialButton btnPlan) {
        updateSlotUI(mealType, card, tvRecipeName, btnPlan, 0);
    }

    private void updateSlotUI(String mealType, View card,
                              TextView tvRecipeName, MaterialButton btnPlan, int kcal) {
        MealPlanEntity plan = currentDayPlans.get(mealType);
        String day = localizeDay(currentDay);
        String meal = localizeMealType(mealType);
        if (plan != null && plan.getRecipeName() != null && !plan.getRecipeName().isEmpty()) {
            String label = kcal > 0
                    ? plan.getRecipeName() + " • " + getString(R.string.meal_plan_kcal_badge, kcal)
                    : plan.getRecipeName();
            tvRecipeName.setText(label);
            tvRecipeName.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextMain));
            card.setBackground(null);
            if (card instanceof com.google.android.material.card.MaterialCardView) {
                com.google.android.material.card.MaterialCardView mcv =
                        (com.google.android.material.card.MaterialCardView) card;
                mcv.setCardBackgroundColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenSurface));
                mcv.setStrokeWidth(Math.round(UiPolishHelper.dpToPx(this, 1)));
            }
            btnPlan.setText(R.string.action_change);
            btnPlan.setContentDescription(getString(
                    R.string.desc_change_meal_slot, meal, day, plan.getRecipeName()));
            card.setContentDescription(getString(
                    R.string.desc_meal_slot, day, meal, plan.getRecipeName()));
        } else {
            tvRecipeName.setText(R.string.meal_plan_empty_prompt);
            tvRecipeName.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextSecondary));
            if (card instanceof com.google.android.material.card.MaterialCardView) {
                com.google.android.material.card.MaterialCardView mcv =
                        (com.google.android.material.card.MaterialCardView) card;
                mcv.setStrokeWidth(0);
            }
            card.setBackground(UiPolishHelper.createDashedCardDrawable(
                    ThemeHelper.resolveColorAttr(this, R.attr.kitchenOutline),
                    ThemeHelper.resolveColorAttr(this, R.attr.kitchenSurfaceTonal),
                    UiPolishHelper.dpToPx(this, 16),
                    UiPolishHelper.dpToPx(this, 1.2f)));
            btnPlan.setText(R.string.action_plan_plus);
            btnPlan.setContentDescription(getString(
                    R.string.desc_plan_meal_slot, meal, day));
            card.setContentDescription(getString(
                    R.string.desc_meal_slot, day, meal,
                    getString(R.string.label_no_meal_planned)));
        }
    }

    private void openRecipePickerDialog(String mealType) {
        diskExecutor.execute(() -> {
            List<RecipeEntity> recipes = db.recipeDao().getAllRecipesList();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (recipes.isEmpty()) {
                    Toast.makeText(this, R.string.toast_no_recipes_add_first, Toast.LENGTH_SHORT).show();
                    return;
                }

                float density = getResources().getDisplayMetrics().density;
                int pad = (int) (16 * density);

                LinearLayout container = new LinearLayout(this);
                container.setOrientation(LinearLayout.VERTICAL);
                container.setPadding(pad, pad / 2, pad, 0);

                TextInputLayout searchLayout = new TextInputLayout(
                        this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
                searchLayout.setHint(getString(R.string.hint_filter_recipes));
                searchLayout.setBoxCornerRadii(12 * density, 12 * density, 12 * density, 12 * density);
                TextInputEditText searchInput = new TextInputEditText(searchLayout.getContext());
                searchInput.setSingleLine(true);
                searchLayout.addView(searchInput);
                container.addView(searchLayout);

                TextView emptyMatches = new TextView(this);
                emptyMatches.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
                emptyMatches.setText(R.string.empty_picker_matches);
                emptyMatches.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextSecondary));
                emptyMatches.setPadding(4, (int) (16 * density), 4, (int) (12 * density));
                emptyMatches.setVisibility(View.GONE);
                container.addView(emptyMatches);

                List<RecipeEntity> visibleRecipes = new ArrayList<>(recipes);
                List<String> visibleLabels = new ArrayList<>();
                for (RecipeEntity r : visibleRecipes) {
                    visibleLabels.add(r.getName() + " (" + RecipeAdapter.localizeCategory(this, r.getCategory()) + ")");
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_list_item_1, visibleLabels);
                ListView listView = new ListView(this);
                listView.setAdapter(adapter);
                LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, (int) (300 * density));
                listParams.topMargin = (int) (8 * density);
                container.addView(listView, listParams);

                AlertDialog pickerDialog = new MaterialAlertDialogBuilder(this)
                        .setTitle(getString(R.string.dialog_select_recipe_slot, localizeDay(currentDay), localizeMealType(mealType)))
                        .setView(container)
                        .setNeutralButton(R.string.action_clear_meal_plan, (d, w) -> clearMealSlot(currentDay, mealType))
                        .setNegativeButton(R.string.action_cancel, null)
                        .create();

                listView.setOnItemClickListener((parent, view, position, id) -> {
                    if (position >= 0 && position < visibleRecipes.size()) {
                        assignRecipeToSlot(currentDay, mealType, visibleRecipes.get(position));
                        pickerDialog.dismiss();
                    }
                });

                searchInput.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void afterTextChanged(Editable s) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        String q = s != null ? s.toString().trim().toLowerCase(Locale.getDefault()) : "";
                        visibleRecipes.clear();
                        visibleLabels.clear();
                        for (RecipeEntity r : recipes) {
                            String localizedCat = RecipeAdapter.localizeCategory(MealPlannerActivity.this, r.getCategory());
                            String nameLower = r.getName() != null ? r.getName().toLowerCase(Locale.getDefault()) : "";
                            String catLower = localizedCat.toLowerCase(Locale.getDefault());
                            if (q.isEmpty() || nameLower.contains(q) || catLower.contains(q)) {
                                visibleRecipes.add(r);
                                visibleLabels.add(r.getName() + " (" + localizedCat + ")");
                            }
                        }
                        adapter.notifyDataSetChanged();
                        boolean hasMatches = !visibleRecipes.isEmpty();
                        listView.setVisibility(hasMatches ? View.VISIBLE : View.GONE);
                        emptyMatches.setVisibility(hasMatches ? View.GONE : View.VISIBLE);
                    }
                });

                pickerDialog.show();
            });
        });
    }

    private void openCopyDayDialog() {
        if (currentDayPlans.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_meals_to_copy, Toast.LENGTH_SHORT).show();
            return;
        }
        final String sourceDay = currentDay;
        final List<String> targetDays = new ArrayList<>();
        final List<String> targetLabels = new ArrayList<>();
        for (String day : CANONICAL_DAYS) {
            if (!day.equalsIgnoreCase(sourceDay)) {
                targetDays.add(day);
                targetLabels.add(localizeDay(day));
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_copy_day_title, localizeDay(sourceDay)))
                .setItems(targetLabels.toArray(new CharSequence[0]), (dialog, which) ->
                        copyDayMealsToTarget(sourceDay, targetDays.get(which)))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void copyDayMealsToTarget(String sourceDay, String targetDay) {
        diskExecutor.execute(() -> {
            List<MealPlanEntity> sourcePlans = db.mealPlanDao().getMealPlansForDay(sourceDay);
            String[] canonicalMeals = new String[]{"Breakfast", "Lunch", "Snacks", "Dinner"};
            Map<String, MealPlanEntity> byMeal = new HashMap<>();
            for (MealPlanEntity plan : sourcePlans) {
                if (plan.getMealType() != null) {
                    byMeal.put(plan.getMealType().toLowerCase(Locale.ROOT), plan);
                }
            }
            for (String mealType : canonicalMeals) {
                MealPlanEntity sourcePlan = byMeal.get(mealType.toLowerCase(Locale.ROOT));
                if (sourcePlan != null) {
                    db.mealPlanDao().insertOrUpdateMealPlan(new MealPlanEntity(
                            targetDay, mealType, sourcePlan.getRecipeId(), sourcePlan.getRecipeName()));
                } else {
                    db.mealPlanDao().deleteMealPlan(targetDay, mealType);
                }
            }
            TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this,
                            getString(R.string.toast_day_plan_copied, localizeDay(sourceDay), localizeDay(targetDay)),
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void assignRecipeToSlot(String day, String mealType, RecipeEntity recipe) {
        diskExecutor.execute(() -> {
            MealPlanEntity plan = new MealPlanEntity(day, mealType, recipe.getId(), recipe.getName());
            db.mealPlanDao().insertOrUpdateMealPlan(plan);
            TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this,
                            getString(R.string.toast_meal_planned, recipe.getName(), localizeDay(day), localizeMealType(mealType)),
                            Toast.LENGTH_SHORT).show();
                    loadMealPlansForDay(day);
                }
            });
        });
    }

    private void clearMealSlot(String day, String mealType) {
        final MealPlanEntity removedPlan = currentDayPlans.get(mealType);
        diskExecutor.execute(() -> {
            db.mealPlanDao().deleteMealPlan(day, mealType);
            TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    loadMealPlansForDay(day);
                    if (removedPlan != null && removedPlan.getRecipeId() > 0) {
                        Snackbar.make(
                                binding.getRoot(),
                                getString(R.string.toast_meal_cleared_undo, localizeMealType(mealType), localizeDay(day)),
                                Snackbar.LENGTH_LONG
                        ).setAction(R.string.action_undo, v -> diskExecutor.execute(() -> {
                            db.mealPlanDao().insertOrUpdateMealPlan(removedPlan);
                            TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    loadMealPlansForDay(day);
                                }
                            });
                        })).show();
                    } else {
                        Toast.makeText(this,
                                getString(R.string.toast_meal_cleared, localizeDay(day), localizeMealType(mealType)),
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
        });
    }

    private void generateGroceryListFromWeekPlan() {
        diskExecutor.execute(() -> {
            List<MealPlanEntity> allPlans = db.mealPlanDao().getAllMealPlansList();
            if (allPlans.isEmpty()) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.toast_no_meals_planned_week, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            Set<String> existingKeys = new HashSet<>();
            for (GroceryItemEntity g : db.groceryDao().getAllGroceryItemsList()) {
                if (!g.isPurchased() && g.getName() != null) {
                    existingKeys.add(g.getName().trim().toLowerCase(Locale.ROOT));
                }
            }

            List<GroceryItemEntity> itemsToAdd = new ArrayList<>();
            for (MealPlanEntity plan : allPlans) {
                RecipeEntity r = db.recipeDao().getRecipeByIdDirect(plan.getRecipeId());
                if (r != null && r.getIngredients() != null && !r.getIngredients().trim().isEmpty()) {
                    String[] lines = r.getIngredients().split("\n|,");
                    for (String line : lines) {
                        String clean = line.trim().replaceAll("^[•\\-\\*]\\s*", "");
                        if (!clean.isEmpty() && existingKeys.add(clean.toLowerCase(Locale.ROOT))) {
                            itemsToAdd.add(new GroceryItemEntity(clean, plan.getRecipeName() + " (" + localizeDay(plan.getDayOfWeek()) + ")"));
                        }
                    }
                }
            }

            if (!itemsToAdd.isEmpty()) {
                db.groceryDao().insertGroceryItems(itemsToAdd);
            }

            final int addedCount = itemsToAdd.size();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                String message = getResources().getQuantityString(
                        R.plurals.dialog_grocery_generated_plurals, addedCount, addedCount);
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.dialog_grocery_generated_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.action_view_grocery_list, (dialog, which) ->
                                startActivity(new Intent(this, GroceryListActivity.class)))
                        .setNegativeButton(R.string.action_ok, null)
                        .show();
            });
        });
    }

    private void showShareMealPlanDialog() {
        String localizedDay = localizeDay(currentDay);
        CharSequence[] options = new CharSequence[]{
                getString(R.string.option_share_selected_day, localizedDay),
                getString(R.string.option_share_full_week)
        };

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_share_meal_plan_title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        shareSelectedDayMealPlan();
                    } else {
                        shareWeeklyMealPlan();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private final MealPlanFormatterUtil.LocalizationProvider shareLocalizer =
            new MealPlanFormatterUtil.LocalizationProvider() {
                @Override
                public String localizeDay(String canonicalDay) {
                    return MealPlannerActivity.this.localizeDay(canonicalDay);
                }

                @Override
                public String localizeMealType(String canonicalMealType) {
                    return MealPlannerActivity.this.localizeMealType(canonicalMealType);
                }
            };

    private void shareSelectedDayMealPlan() {
        final String dayToShare = currentDay;
        diskExecutor.execute(() -> {
            List<MealPlanEntity> dayPlans = db.mealPlanDao().getMealPlansForDay(dayToShare);
            String localizedDay = localizeDay(dayToShare);
            String formatted = MealPlanFormatterUtil.formatSingleDayPlan(
                    getString(R.string.day_meal_schedule, localizedDay),
                    dayPlans,
                    getString(R.string.label_flexible_rest),
                    getString(R.string.share_meal_plan_footer),
                    shareLocalizer
            );
            if (formatted.isEmpty()) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.toast_no_meals_to_share, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, formatted);
                startActivity(Intent.createChooser(shareIntent,
                        getString(R.string.share_day_meal_plan_chooser, localizedDay)));
            });
        });
    }

    private void shareWeeklyMealPlan() {
        diskExecutor.execute(() -> {
            List<MealPlanEntity> plans = db.mealPlanDao().getAllMealPlansList();
            String formatted = MealPlanFormatterUtil.formatWeeklyPlan(
                    getString(R.string.title_meal_planner),
                    CANONICAL_DAYS,
                    plans,
                    getString(R.string.label_flexible_rest),
                    getString(R.string.share_meal_plan_footer),
                    shareLocalizer
            );
            if (formatted.isEmpty()) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.toast_no_meals_to_share, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, formatted);
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_meal_plan_chooser)));
            });
        });
    }

    private String localizeDay(String canonicalDay) {
        if ("Monday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_monday);
        if ("Tuesday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_tuesday);
        if ("Wednesday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_wednesday);
        if ("Thursday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_thursday);
        if ("Friday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_friday);
        if ("Saturday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_saturday);
        if ("Sunday".equalsIgnoreCase(canonicalDay)) return getString(R.string.day_sunday);
        return canonicalDay;
    }

    private String localizeMealType(String canonicalMeal) {
        if ("Breakfast".equalsIgnoreCase(canonicalMeal)) return getString(R.string.meal_breakfast);
        if ("Lunch".equalsIgnoreCase(canonicalMeal)) return getString(R.string.meal_lunch);
        if ("Snacks".equalsIgnoreCase(canonicalMeal)) return getString(R.string.meal_snacks);
        if ("Dinner".equalsIgnoreCase(canonicalMeal)) return getString(R.string.meal_dinner);
        return canonicalMeal;
    }
}
